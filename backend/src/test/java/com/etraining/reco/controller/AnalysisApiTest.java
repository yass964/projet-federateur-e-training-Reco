package com.etraining.reco.controller;

import com.etraining.reco.client.AiClient;
import com.etraining.reco.client.AiContract;
import com.etraining.reco.config.SecurityConfig;
import com.etraining.reco.entity.Level;
import com.etraining.reco.entity.Recommendation;
import com.etraining.reco.entity.Theme;
import com.etraining.reco.entity.User;
import com.etraining.reco.exception.ApiException;
import com.etraining.reco.repository.RecommendationRepository;
import com.etraining.reco.repository.ThemeRepository;
import com.etraining.reco.repository.UserRepository;
import com.etraining.reco.service.AnalysisService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests d'intégration de la couche web : contrôleur, validation, sécurité, service et gestion d'erreurs sont réels.
 * Le micro-service IA (AiClient) et les repositories sont mockés : ni réseau, ni base de données.
 */
@WebMvcTest(controllers = {AnalysisController.class, HealthController.class})
@Import({SecurityConfig.class, AnalysisService.class})
class AnalysisApiTest {

    private static final String EMAIL = "candidat@example.com";
    private static final String VALID_BODY = """
            {"objectives": "Je veux automatiser mes déploiements", "skills": "Git", "level": "INTERMEDIAIRE"}
            """;

    @Autowired
    private MockMvc mvc;

    @MockBean
    private AiClient aiClient;
    @MockBean
    private UserRepository users;
    @MockBean
    private ThemeRepository themes;
    @MockBean
    private RecommendationRepository recommendations;

    @BeforeEach
    void setUp() {
        User candidate = mock(User.class);
        when(candidate.getId()).thenReturn(2L);
        when(candidate.getRole()).thenReturn("CANDIDAT");
        when(users.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(candidate));

        Theme theme = mock(Theme.class);
        when(theme.getId()).thenReturn(23L);
        when(theme.getTitle()).thenReturn("CI/CD avec GitHub Actions");
        when(theme.getDescription()).thenReturn("Pipelines automatisés");
        when(theme.getLevel()).thenReturn(Level.INTERMEDIAIRE);
        when(theme.getPrerequisites()).thenReturn("Git");
        when(theme.getKeywords()).thenReturn(Set.of("ci"));
        when(themes.findActiveWithKeywords()).thenReturn(List.of(theme));
        when(themes.findPopularThemeIds()).thenReturn(List.of(23L));

        when(recommendations.save(any(Recommendation.class))).thenAnswer(invocation -> {
            Recommendation saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 42L);
            return saved;
        });
    }

    private static AiContract.RecommendResponse aiResponse(long themeId) {
        var item = new AiContract.Item(themeId, "Mock theme", 0.95, List.of("ci"), "Mock result");
        return new AiContract.RecommendResponse(2L, "embedding_similarity", List.of(item), List.of(), "mock-v1", 12);
    }

    private ResultActions analyze(String body) throws Exception {
        return mvc.perform(post("/api/v1/analyze")
                .with(user(EMAIL).roles("CANDIDAT"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    @Test
    void healthCheckRepond200() throws Exception {
        mvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("healthy"));
    }

    @Test
    void analyseNominaleRenvoie201AvecStructureComplete() throws Exception {
        when(aiClient.recommend(any())).thenReturn(aiResponse(23L));

        analyze(VALID_BODY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.candidateId").value(2))
                .andExpect(jsonPath("$.strategy").value("embedding_similarity"))
                .andExpect(jsonPath("$.modelVersion").value("mock-v1"))
                .andExpect(jsonPath("$.latencyMs").value(12))
                .andExpect(jsonPath("$.recommendations[0].rank").value(1))
                .andExpect(jsonPath("$.recommendations[0].themeName").value("CI/CD avec GitHub Actions"))
                .andExpect(jsonPath("$.recommendations[0].score").value(0.95));
    }

    @Test
    void leMockInterceptLAppelIa() throws Exception {
        when(aiClient.recommend(any())).thenReturn(aiResponse(23L));

        analyze(VALID_BODY).andExpect(status().isCreated());

        var sent = ArgumentCaptor.forClass(AiContract.RecommendRequest.class);
        verify(aiClient).recommend(sent.capture());
        assertEquals(2L, sent.getValue().candidateId());
        assertEquals("Je veux automatiser mes déploiements", sent.getValue().profile().objectives());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{\"objectives\": \"abcd\"}",
        "{\"skills\": \"Git\"}",
        "{\"objectives\": \"Apprendre Java\", \"level\": \"EXPERT\"}"
    })
    void payloadInvalideRenvoie422SansAppelerLIa(String body) throws Exception {
        analyze(body)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        verifyNoInteractions(aiClient);
    }

    @Test
    void iaTropLenteRenvoie504SansRienEnregistrer() throws Exception {
        when(aiClient.recommend(any()))
                .thenThrow(new ApiException(HttpStatus.GATEWAY_TIMEOUT, "AI_TIMEOUT", "Trop lent"));

        analyze(VALID_BODY)
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.code").value("AI_TIMEOUT"));

        verify(recommendations, never()).save(any());
    }

    @Test
    void themeInventeParLIaRenvoie502SansRienEnregistrer() throws Exception {
        when(aiClient.recommend(any())).thenReturn(aiResponse(999L));

        analyze(VALID_BODY)
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("AI_INVALID_OUTPUT"));

        verify(recommendations, never()).save(any());
    }

    @Test
    void analyseSansConnexionRenvoie401() throws Exception {
        mvc.perform(post("/api/v1/analyze")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(aiClient);
    }
}
