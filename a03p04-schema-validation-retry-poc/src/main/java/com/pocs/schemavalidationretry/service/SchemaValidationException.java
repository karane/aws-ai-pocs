package com.pocs.schemavalidationretry.service;

public class SchemaValidationException extends RuntimeException {

    public SchemaValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
