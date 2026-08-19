package com.example.lambdas.domain.model;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

/**
 * Funcion Lambda que la aplicacion sabe invocar, identificada por un alias logico
 * (lo que expone la API) desacoplado de su nombre fisico en AWS.
 */
public record LambdaFunction(
        String alias,
        String name,
        String qualifier,
        Duration timeout) {

    public LambdaFunction {
        Objects.requireNonNull(alias, "alias es obligatorio");
        Objects.requireNonNull(name, "name es obligatorio");
        Objects.requireNonNull(timeout, "timeout es obligatorio");
        if (alias.isBlank()) {
            throw new IllegalArgumentException("alias no puede estar vacio");
        }
        if (name.isBlank()) {
            throw new IllegalArgumentException("name no puede estar vacio");
        }
        if (timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("timeout debe ser positivo");
        }
    }

    /** Version o alias de AWS a invocar; vacio significa $LATEST. */
    public Optional<String> qualifierOpt() {
        return Optional.ofNullable(qualifier).filter(q -> !q.isBlank());
    }
}
