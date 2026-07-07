package com.exemplo.mecostcenter.exception;

public class InvalidWebhookPayloadException extends RuntimeException {
    public InvalidWebhookPayloadException(String message) { super(message); }
}
