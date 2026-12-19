package com.etraining.reco.exception;

import java.time.OffsetDateTime;
import java.util.List;

/** Corps JSON de toutes les erreurs de l'API (jamais de stack trace côté client). */
public record ApiError(int status, String error, String code, String message, List<FieldIssue> details,
                       OffsetDateTime timestamp) {

    public record FieldIssue(String field, String message) {
    }
}
