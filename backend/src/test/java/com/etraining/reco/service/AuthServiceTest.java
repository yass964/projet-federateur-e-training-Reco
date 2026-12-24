package com.etraining.reco.service;

import com.etraining.reco.dto.RegisterRequest;
import com.etraining.reco.entity.User;
import com.etraining.reco.exception.ApiException;
import com.etraining.reco.repository.CandidateProfileRepository;
import com.etraining.reco.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;

class AuthServiceTest {

    private UserRepository users;
    private CandidateProfileRepository profiles;
    private BCryptPasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        profiles = mock(CandidateProfileRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthService(users, profiles, passwordEncoder);
    }

    @Test
    void inscriptionNormaliseEmailEtHashLeMotDePasse() {
        when(users.existsByEmailIgnoreCase("candidate@example.com")).thenReturn(false);
        when(users.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var request = new RegisterRequest("  Alex ", "Martin", " Candidate@Example.com ", "Password123!");

        User user = authService.register(request);

        assertEquals("Alex", user.getFirstName());
        assertEquals("candidate@example.com", user.getEmail());
        assertTrue(passwordEncoder.matches("Password123!", user.getHashedPassword()));
        assertEquals("CANDIDAT", user.getRole());
        verify(profiles).save(any());
    }

    @Test
    void inscriptionRefuseUnEmailDejaUtilise() {
        when(users.existsByEmailIgnoreCase("candidate@example.com")).thenReturn(true);

        ApiException error = assertThrows(ApiException.class, () -> authService.register(
                new RegisterRequest("Alex", "Martin", "candidate@example.com", "Password123!")));

        assertEquals("EMAIL_ALREADY_USED", error.getCode());
        verify(users, never()).saveAndFlush(any());
        verify(profiles, never()).save(any());
    }
}
