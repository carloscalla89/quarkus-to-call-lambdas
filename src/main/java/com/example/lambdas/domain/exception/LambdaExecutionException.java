package com.example.lambdas.domain.exception;

import com.example.lambdas.domain.model.LambdaInvocationResult;

/** AWS ejecuto la funcion pero el handler termino en error (Unhandled / Handled). */
public class LambdaExecutionException extends RuntimeException {

    private final transient LambdaInvocationResult result;

    public LambdaExecutionException(LambdaInvocationResult result) {
        super("La funcion '" + result.alias() + "' fallo durante su ejecucion: " + result.functionError());
        this.result = result;
    }

    public LambdaInvocationResult getResult() {
        return result;
    }
}
