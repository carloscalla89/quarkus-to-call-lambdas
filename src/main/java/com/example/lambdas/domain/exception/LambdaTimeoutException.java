package com.example.lambdas.domain.exception;

import java.time.Duration;

/** La invocacion supero el timeout configurado para esa funcion. */
public class LambdaTimeoutException extends RuntimeException {

    private final String alias;

    public LambdaTimeoutException(String alias, Duration timeout) {
        super("La funcion '" + alias + "' no respondio en " + timeout.toMillis() + " ms");
        this.alias = alias;
    }

    public String getAlias() {
        return alias;
    }
}
