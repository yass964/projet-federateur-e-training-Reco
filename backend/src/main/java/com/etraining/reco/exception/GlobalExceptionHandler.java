package com.etraining.reco.exception;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * Sémantique HTTP centralisée :
 *  422 payload invalide | 404 ressource introuvable | 502/503/504 problème côté micro-service IA | 500 imprévu.
 * Spring renvoie 400 par défaut pour une validation qui échoue : on le remplace ici par 422 (cahier des charges).
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static ResponseEntity<Object> build(HttpStatus status, String code, String message,
                                                List<ApiError.FieldIssue> details) {
        ApiError body = new ApiError(status.value(), status.getReasonPhrase(), code, message, details,
                OffsetDateTime.now());
        return ResponseEntity.status(status).body(body);
    }

    /** Contraintes Bean Validation violées (@NotBlank, @Size, @Positive…) -> 422. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        List<ApiError.FieldIssue> issues = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> new ApiError.FieldIssue(e.getField(), e.getDefaultMessage()))
                .toList();
        return build(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDATION_ERROR",
                "La requête ne respecte pas le contrat de l'API.", issues);
    }

    /** Corps illisible : type/valeur hors contrat (ex. level = EXPERT) -> 422 ; JSON syntaxiquement cassé -> 400. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        Throwable cause = ex.getCause();
        if (cause instanceof InvalidFormatException ife) {
            String field = ife.getPath().isEmpty() ? "body"
                    : String.valueOf(ife.getPath().get(ife.getPath().size() - 1).getFieldName());
            String hint = ife.getTargetType() != null && ife.getTargetType().isEnum()
                    ? " Valeurs autorisées : " + Arrays.toString(ife.getTargetType().getEnumConstants()) + "."
                    : "";
            return build(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDATION_ERROR",
                    "La requête ne respecte pas le contrat de l'API.",
                    List.of(new ApiError.FieldIssue(field, "Valeur invalide : « " + ife.getValue() + " »." + hint)));
        }
        if (cause instanceof MismatchedInputException) {
            return build(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDATION_ERROR",
                    "La requête ne respecte pas le contrat de l'API (type de champ incorrect).", List.of());
        }
        return build(HttpStatus.BAD_REQUEST, "MALFORMED_JSON", "Corps de requête absent ou JSON invalide.", List.of());
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Object> handleApiException(ApiException ex) {
        if (ex.getStatus().is5xxServerError()) {
            log.warn("{} : {}", ex.getCode(), ex.getMessage());
        }
        return build(ex.getStatus(), ex.getCode(), ex.getMessage(), List.of());
    }

    /** Filet de sécurité : jamais de stack trace renvoyée au client, jamais de crash serveur. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception ex) {
        log.error("Erreur inattendue", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Erreur interne du serveur.", List.of());
    }
}
