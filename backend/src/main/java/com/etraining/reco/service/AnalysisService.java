package com.etraining.reco.service;

import com.etraining.reco.client.AiClient;
import com.etraining.reco.client.AiContract;
import com.etraining.reco.dto.AnalysisRequest;
import com.etraining.reco.dto.AnalysisResponse;
import com.etraining.reco.dto.RecommendedTheme;
import com.etraining.reco.entity.Recommendation;
import com.etraining.reco.entity.RecommendationItem;
import com.etraining.reco.entity.Theme;
import com.etraining.reco.entity.User;
import com.etraining.reco.exception.ApiException;
import com.etraining.reco.repository.RecommendationRepository;
import com.etraining.reco.repository.ThemeRepository;
import com.etraining.reco.repository.UserRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Logique applicative de l'analyse IA (aucune requête HTTP entrante, aucun SQL ici) :
 *  1. vérifie le candidat, 2. charge le catalogue actif, 3. appelle le micro-service IA,
 *  4. contrôle la réponse, 5. persiste l'analyse, 6. renvoie un DTO.
 * L'appel IA se fait HORS transaction : aucune connexion à la base n'est retenue pendant l'inférence.
 */
@Service
public class AnalysisService {

    private static final Set<String> STRATEGIES = Set.of("embedding_similarity", "popular_fallback");

    private final UserRepository users;
    private final ThemeRepository themes;
    private final RecommendationRepository recommendations;
    private final AiClient aiClient;
    private final ObjectMapper objectMapper;

    public AnalysisService(UserRepository users, ThemeRepository themes, RecommendationRepository recommendations,
                           AiClient aiClient, ObjectMapper objectMapper) {
        this.users = users;
        this.themes = themes;
        this.recommendations = recommendations;
        this.aiClient = aiClient;
        this.objectMapper = objectMapper;
    }

    public AnalysisResponse analyze(AnalysisRequest request, String email) {
        User candidate = users.findByEmailIgnoreCase(email)
                .filter(user -> "CANDIDAT".equals(user.getRole()))
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "CANDIDATE_ACCOUNT_REQUIRED",
                        "Cette analyse est réservée aux comptes candidat."));

        List<Theme> catalogue = themes.findActiveWithKeywords();
        if (catalogue.isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "NO_ACTIVE_THEME",
                    "Le catalogue ne contient aucun thème actif.");
        }
        List<Long> popularIds = themes.findPopularThemeIds().stream().map(Number::longValue).toList();

        AiContract.RecommendResponse ai = aiClient.recommend(
                toAiRequest(request, candidate.getId(), catalogue, popularIds));

        Map<Long, Theme> byId = catalogue.stream().collect(Collectors.toMap(Theme::getId, Function.identity()));
        checkAiResponse(ai, byId);

        Recommendation reco = new Recommendation(
                candidate.getId(),
                profileSnapshot(request),
                ai.strategy(),
                ai.modelVersion(),
                ai.latencyMs(),
                copy(ai.warnings()),
                objectMapper.convertValue(ai, new TypeReference<Map<String, Object>>() {
                }));
        int rank = 1;
        for (AiContract.Item item : ai.recommendations()) {
            reco.addItem(new RecommendationItem(
                    item.themeId(), rank++, (float) item.score(),
                    copy(item.matchedKeywords()),
                    item.reason()));
        }

        Recommendation saved = recommendations.save(reco);   // insertion atomique (cascade sur les 3 items)
        return toResponse(saved, byId);
    }

    private AiContract.RecommendRequest toAiRequest(AnalysisRequest request, Long candidateId, List<Theme> catalogue,
                                                    List<Long> popularIds) {
        List<AiContract.ThemeIn> themeList = catalogue.stream()
                .map(t -> new AiContract.ThemeIn(
                        t.getId(), t.getTitle(), t.getDescription(), t.getLevel().name(), t.getPrerequisites(),
                        t.getKeywords().stream().sorted().toList()))
                .toList();
        AiContract.Profile profile = new AiContract.Profile(
                request.objectives(),
                request.skills() == null ? "" : request.skills(),
                request.level() == null ? null : request.level().name());
        return new AiContract.RecommendRequest(candidateId, profile, themeList, popularIds);
    }

    /** Zéro confiance : on ne persiste jamais une sortie IA incohérente avec le catalogue ou la base. */
    private void checkAiResponse(AiContract.RecommendResponse ai, Map<Long, Theme> byId) {
        boolean valid = ai.strategy() != null && STRATEGIES.contains(ai.strategy())
                && ai.modelVersion() != null && !ai.modelVersion().isBlank()
                && ai.recommendations() != null
                && !ai.recommendations().isEmpty() && ai.recommendations().size() <= 3
                && ai.recommendations().stream().allMatch(i -> i.themeId() != null && byId.containsKey(i.themeId())
                && i.reason() != null && i.score() >= 0.0 && i.score() <= 1.0);
        if (!valid) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "AI_INVALID_OUTPUT",
                    "La réponse du micro-service IA est incohérente avec le contrat ou le catalogue.");
        }
    }

    private static List<String> copy(List<String> source) {
        return source == null ? new ArrayList<String>() : new ArrayList<String>(source);
    }

    private String profileSnapshot(AnalysisRequest request) {
        return "Objectifs : " + request.objectives()
                + "\nCompétences : " + (request.skills() == null ? "" : request.skills())
                + "\nNiveau : " + (request.level() == null ? "non précisé" : request.level().name());
    }

    private AnalysisResponse toResponse(Recommendation saved, Map<Long, Theme> byId) {
        List<RecommendedTheme> items = saved.getItems().stream()
                .map(i -> new RecommendedTheme(i.getItemRank(), i.getThemeId(), byId.get(i.getThemeId()).getTitle(),
                        i.getScore(), i.getMatchedKeywords(), i.getReason()))
                .toList();
        return new AnalysisResponse(saved.getId(), saved.getCandidateId(), saved.getStrategy(),
                saved.getModelVersion(), items, saved.getWarnings(), saved.getLatencyMs(), saved.getCreatedAt());
    }
}
