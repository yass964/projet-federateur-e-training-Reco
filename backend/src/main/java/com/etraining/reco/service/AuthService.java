package com.etraining.reco.service;

import com.etraining.reco.dto.AuthResponse;
import com.etraining.reco.dto.RegisterRequest;
import com.etraining.reco.entity.CandidateProfile;
import com.etraining.reco.entity.User;
import com.etraining.reco.exception.ApiException;
import com.etraining.reco.repository.CandidateProfileRepository;
import com.etraining.reco.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository users;
    private final CandidateProfileRepository profiles;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository users, CandidateProfileRepository profiles, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.profiles = profiles;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "PASSWORD_TOO_LONG",
                    "Le mot de passe ne peut pas dépasser 72 octets.");
        }
        if (users.existsByEmailIgnoreCase(email)) {
            throw emailAlreadyUsed();
        }

        User user = new User(request.firstName().trim(), request.lastName().trim(), email,
                passwordEncoder.encode(request.password()), "CANDIDAT");
        User saved;
        try {
            saved = users.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            throw emailAlreadyUsed();
        }
        profiles.save(new CandidateProfile(saved.getId()));
        return saved;
    }

    @Transactional(readOnly = true)
    public AuthResponse profile(String email) {
        User user = users.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_SESSION",
                        "La session n'est plus valide."));
        return new AuthResponse(user.getFirstName(), user.getLastName(), user.getEmail());
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static ApiException emailAlreadyUsed() {
        return new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_USED",
                "Un compte utilise déjà cette adresse e-mail.");
    }
}
