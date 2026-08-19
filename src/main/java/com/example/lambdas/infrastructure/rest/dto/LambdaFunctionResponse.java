package com.example.lambdas.infrastructure.rest.dto;

/** Vista publica de una funcion del catalogo. */
public record LambdaFunctionResponse(
        String alias,
        String name,
        String qualifier,
        long timeoutMillis) {
}
