package com.exemplo.mecostcenter.exception;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(InvalidWebhookPayloadException.class)
    public ResponseEntity<?> handleInvalidWebhookPayloadException(InvalidWebhookPayloadException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }
    @ExceptionHandler(MeApiClientException.class)
    public ResponseEntity<?> handleMeApiClientException(MeApiClientException ex) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode());
        String body = ex.getResponseBody();
        if (!StringUtils.hasText(body)) {
            return ResponseEntity.status(status == null ? HttpStatus.BAD_GATEWAY : status).body(Map.of("error", "Erro retornado pela API do ME"));
        }
        MediaType ct = (body.trim().startsWith("{") || body.trim().startsWith("[")) ? MediaType.APPLICATION_JSON : MediaType.TEXT_PLAIN;
        return ResponseEntity.status(status == null ? HttpStatus.BAD_GATEWAY : status).contentType(ct).body(body);
    }
}
