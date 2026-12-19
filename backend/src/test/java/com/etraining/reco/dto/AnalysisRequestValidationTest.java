package com.etraining.reco.dto;

import com.etraining.reco.entity.Level;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Teste le contrat d'entrée sans démarrer Spring ni la base : ce qui est refusé ici donne HTTP 422. */
class AnalysisRequestValidationTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void requeteValideEstAcceptee() {
        var request = new AnalysisRequest(2L, "Je veux automatiser mes déploiements", "Git, Docker", Level.INTERMEDIAIRE);
        assertTrue(VALIDATOR.validate(request).isEmpty());
    }

    @Test
    void objectifsTropCourtsSontRefuses() {
        var request = new AnalysisRequest(2L, "abc", null, null);
        assertEquals(1, VALIDATOR.validate(request).size());
    }

    @Test
    void objectifsVidesSontRefuses() {
        var request = new AnalysisRequest(2L, "   ", null, null);
        assertTrue(VALIDATOR.validate(request).size() >= 1);
    }

    @Test
    void identifiantCandidatObligatoireEtPositif() {
        assertEquals(1, VALIDATOR.validate(new AnalysisRequest(null, "Objectif valide", null, null)).size());
        assertEquals(1, VALIDATOR.validate(new AnalysisRequest(-5L, "Objectif valide", null, null)).size());
    }
}
