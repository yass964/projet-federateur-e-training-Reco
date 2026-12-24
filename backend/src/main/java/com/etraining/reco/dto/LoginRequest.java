package com.etraining.reco.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Connexion d'un candidat")
public record LoginRequest(
        @NotBlank(message = "L'e-mail est obligatoire")
        @Email(message = "L'adresse e-mail n'est pas valide")
        String email,

        @NotBlank(message = "Le mot de passe est obligatoire")
        String password) {
}
