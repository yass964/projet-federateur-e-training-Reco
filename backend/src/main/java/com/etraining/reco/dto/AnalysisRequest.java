package com.etraining.reco.dto;

import com.etraining.reco.entity.Level;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * DTO d'entrée de POST /api/v1/analyze : contient uniquement ce que le client a le droit d'envoyer.
 * Toute violation déclenche une réponse HTTP 422 (voir GlobalExceptionHandler).
 */
@Schema(description = "Profil d'un candidat à analyser")
public record AnalysisRequest(

        @Schema(description = "Identifiant du candidat (table users)", example = "2")
        @NotNull(message = "candidateId est obligatoire")
        @Positive(message = "candidateId doit être strictement positif")
        Long candidateId,

        @Schema(description = "Objectifs du candidat en texte libre (5 caractères minimum)",
                example = "Je veux automatiser mes déploiements à chaque push")
        @NotBlank(message = "objectives ne peut pas être vide")
        @Size(min = 5, max = 2000, message = "objectives doit contenir entre 5 et 2000 caractères")
        String objectives,

        @Schema(description = "Compétences actuelles (optionnel)", example = "Git, Docker")
        @Size(max = 2000, message = "skills ne doit pas dépasser 2000 caractères")
        String skills,

        @Schema(description = "Niveau du candidat (optionnel)", example = "INTERMEDIAIRE")
        Level level) {
}
