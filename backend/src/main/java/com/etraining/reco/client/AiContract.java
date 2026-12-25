package com.etraining.reco.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.util.List;

/**
 * Contrat JSON du micro-service IA (POST /recommend), en snake_case comme le schéma Pydantic
 * de ai-service/poc_inference.py et les exemples de data/recommend_request_example.json.
 */
public final class AiContract {

    private AiContract() {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RecommendRequest(Long candidateId, Profile profile, List<ThemeIn> themes,
                                   List<Long> popularThemeIds) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Profile(String objectives, String skills, String level) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ThemeIn(Long themeId, String title, String description, String level, String prerequisites,
                          List<String> keywords) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RecommendResponse(Long candidateId, String strategy, List<Item> recommendations,
                                    List<String> warnings, String modelVersion, Integer latencyMs) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Item(Long themeId, String themeName, double score, List<String> matchedKeywords, String reason) {
    }
}
