package com.etraining.reco.client;

import com.etraining.reco.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.SocketTimeoutException;

/** Appel HTTP synchrone du micro-service IA. Traduit chaque défaillance en statut HTTP sémantique. */
@Component
public class AiClient {

    private static final Logger log = LoggerFactory.getLogger(AiClient.class);

    private final RestClient restClient;

    public AiClient(RestClient aiRestClient) {
        this.restClient = aiRestClient;
    }

    public AiContract.RecommendResponse recommend(AiContract.RecommendRequest request) {
        try {
            AiContract.RecommendResponse response = restClient.post()
                    .uri("/recommend")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(AiContract.RecommendResponse.class);
            if (response == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "AI_EMPTY_RESPONSE",
                        "Le micro-service IA a renvoyé une réponse vide.");
            }
            return response;
        } catch (RestClientResponseException ex) {
            // Le service IA a répondu avec un statut d'erreur (4xx/5xx)
            log.warn("Le micro-service IA a répondu {} : {}", ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "AI_BAD_RESPONSE",
                    "Le micro-service IA a refusé la requête (HTTP " + ex.getStatusCode().value() + ").");
        } catch (RestClientException ex) {
            // Le timeout peut surgir à l'envoi OU pendant la lecture de la réponse : Spring l'emballe alors dans
            // une RestClientException générique. On cherche donc le SocketTimeoutException dans toute la chaîne.
            if (isTimeout(ex)) {
                throw new ApiException(HttpStatus.GATEWAY_TIMEOUT, "AI_TIMEOUT",
                        "Le micro-service IA a mis trop de temps à répondre.");
            }
            if (ex instanceof ResourceAccessException) {
                log.warn("Micro-service IA injoignable : {}", ex.getMessage());
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_UNAVAILABLE",
                        "Le micro-service IA est injoignable.");
            }
            log.warn("Réponse du micro-service IA illisible : {}", ex.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "AI_BAD_RESPONSE",
                    "La réponse du micro-service IA est illisible.");
        }
    }

    private static boolean isTimeout(Throwable error) {
        for (Throwable t = error; t != null; t = (t.getCause() == t ? null : t.getCause())) {
            if (t instanceof SocketTimeoutException) {
                return true;
            }
        }
        return false;
    }
}
