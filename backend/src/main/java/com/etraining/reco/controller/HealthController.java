package com.etraining.reco.controller;

import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Sonde de disponibilité : publique, sans accès à la base ni au service IA. */
@RestController
public class HealthController {

    @GetMapping("/health")
    @Operation(summary = "État du backend")
    public Map<String, String> health() {
        return Map.of("status", "healthy");
    }
}
