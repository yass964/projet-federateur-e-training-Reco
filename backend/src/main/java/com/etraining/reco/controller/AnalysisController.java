package com.etraining.reco.controller;

import com.etraining.reco.dto.AnalysisRequest;
import com.etraining.reco.dto.AnalysisResponse;
import com.etraining.reco.exception.ApiError;
import com.etraining.reco.service.AnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Couche HTTP uniquement : valide le DTO, délègue au service, fixe le statut. Aucune logique métier ici. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Analyse IA", description = "Recommandation de thèmes de formation par similarité sémantique")
public class AnalysisController {

    private final AnalysisService analysisService;

    public AnalysisController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @PostMapping("/analyze")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Analyser un profil et recommander 3 thèmes",
            description = "Envoie le profil au micro-service IA (FastAPI), enregistre l'analyse dans PostgreSQL "
                    + "(tables recommendations et recommendation_items) "
                    + "et renvoie le top 3 avec score et justification.")
    @ApiResponse(responseCode = "201", description = "Analyse créée et persistée",
            content = @Content(schema = @Schema(implementation = AnalysisResponse.class)))
    @ApiResponse(responseCode = "401", description = "Authentification requise",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "Compte candidat requis",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "422", description = "Payload invalide (texte trop court, niveau inconnu, "
            + "champ manquant…)",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "502", description = "Réponse incohérente du micro-service IA",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "503", description = "Micro-service IA injoignable",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "504", description = "Micro-service IA trop lent (timeout)",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public AnalysisResponse analyze(@Valid @RequestBody AnalysisRequest request, Authentication authentication) {
        return analysisService.analyze(request, authentication.getName());
    }
}
