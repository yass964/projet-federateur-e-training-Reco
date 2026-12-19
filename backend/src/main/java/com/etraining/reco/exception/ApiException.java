package com.etraining.reco.exception;

import org.springframework.http.HttpStatus;

/** Erreur métier ou d'intégration portant son statut HTTP et un code applicatif explicite. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}
