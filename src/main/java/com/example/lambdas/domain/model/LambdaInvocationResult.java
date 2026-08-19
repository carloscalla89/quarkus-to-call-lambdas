package com.example.lambdas.domain.model;

import java.util.Objects;
import java.util.Optional;

/**
 * Resultado de una invocacion en modo RequestResponse.
 *
 * <p>Importante: un {@code statusCode} 200 solo dice que AWS ejecuto la funcion. Si el
 * handler lanzo una excepcion, AWS lo indica en {@code functionError} manteniendo el 200,
 * de ahi que {@link #isSuccessful()} compruebe ambas cosas.</p>
 */
public record LambdaInvocationResult(
        String alias,
        int statusCode,
        String payload,
        String functionError,
        String executedVersion) {

    public LambdaInvocationResult {
        Objects.requireNonNull(alias, "alias es obligatorio");
    }

    public boolean hasFunctionError() {
        return functionError != null && !functionError.isBlank();
    }

    public boolean isSuccessful() {
        return statusCode >= 200 && statusCode < 300 && !hasFunctionError();
    }

    public Optional<String> executedVersionOpt() {
        return Optional.ofNullable(executedVersion);
    }
}
