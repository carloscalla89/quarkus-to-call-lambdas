package com.example.lambdas.domain.exception;

/** Fallo de transporte o de AWS al invocar la funcion (red, permisos, throttling, timeout). */
public class LambdaInvocationException extends RuntimeException {

    private final String alias;

    public LambdaInvocationException(String alias, String message, Throwable cause) {
        super(message, cause);
        this.alias = alias;
    }

    public String getAlias() {
        return alias;
    }
}
