package com.example.lambdas.infrastructure.rest.dto;

import com.fasterxml.jackson.databind.JsonNode;

/** Respuesta expuesta al cliente REST tras invocar una Lambda. */
public record InvocationResponse(
        String alias,
        int statusCode,
        String executedVersion,
        JsonNode payload) {
}
