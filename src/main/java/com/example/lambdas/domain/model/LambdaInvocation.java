package com.example.lambdas.domain.model;

import java.util.Objects;

/**
 * Peticion resuelta y lista para enviarse a AWS: la funcion destino mas el payload
 * en crudo (JSON serializado) que recibira el handler.
 */
public record LambdaInvocation(LambdaFunction function, String payload) {

    private static final String EMPTY_JSON = "{}";

    public LambdaInvocation {
        Objects.requireNonNull(function, "function es obligatoria");
        if (payload == null || payload.isBlank()) {
            payload = EMPTY_JSON;
        }
    }
}
