package com.etraining.reco.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Un thème recommandé (une ligne du top 3)")
public record RecommendedTheme(
        @Schema(example = "1") int rank,
        @Schema(example = "23") Long themeId,
        @Schema(example = "CI/CD avec GitHub Actions") String themeName,
        @Schema(description = "Similarité cosinus, entre 0 et 1", example = "0.5343") float score,
        List<String> matchedKeywords,
        @Schema(example = "Proximité sémantique avec votre objectif (niveau adapté au vôtre).") String reason) {
}
