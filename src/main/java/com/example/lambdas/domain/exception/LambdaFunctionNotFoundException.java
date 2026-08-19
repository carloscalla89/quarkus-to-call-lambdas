package com.example.lambdas.domain.exception;

/** El alias solicitado no esta declarado en el catalogo de funciones. */
public class LambdaFunctionNotFoundException extends RuntimeException {

    private final String alias;

    public LambdaFunctionNotFoundException(String alias) {
        super("No existe ninguna funcion Lambda configurada con el alias '" + alias + "'");
        this.alias = alias;
    }

    public String getAlias() {
        return alias;
    }
}
