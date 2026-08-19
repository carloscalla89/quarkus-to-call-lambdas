package com.example.lambdas.infrastructure.rest.dto;

import java.time.Instant;

/** Cuerpo homogeneo de error para toda la API. */
public record ErrorResponse(String code, String message, Instant timestamp) {

    public static ErrorResponse of(String code, String message) {
        return new ErrorResponse(code, message, Instant.now());
    }
}
