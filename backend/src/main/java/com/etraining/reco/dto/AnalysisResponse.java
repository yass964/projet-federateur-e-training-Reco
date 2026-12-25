package com.etraining.reco.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.List;

/** DTO de sortie : structure garantie pour le frontend, sans aucune entité JPA exposée. */
@Schema(description = "Résultat de l'analyse IA, tel qu'enregistré en base")
public record AnalysisResponse(
        @Schema(description = "Identifiant de l'analyse (recommendations.id)", example = "2") Long id,
        @Schema(example = "2") Long candidateId,
        @Schema(description = "embedding_similarity ou popular_fallback", example = "embedding_similarity")
        String strategy,
        @Schema(example = "minilm-multilingual-v1") String modelVersion,
        List<RecommendedTheme> recommendations,
        @Schema(description = "Avertissements destinés à l'utilisateur (repli, troncature…)") List<String> warnings,
        @Schema(description = "Latence de l'inférence IA, en millisecondes", example = "19") Integer latencyMs,
        OffsetDateTime createdAt) {
}
