package com.example.lambdas.domain.port.in;

import com.example.lambdas.domain.model.LambdaInvocationResult;

import io.smallrye.mutiny.Uni;

/**
 * Puerto de entrada: invocar una Lambda de forma sincrona desde el punto de vista del
 * cliente REST (una peticion, una respuesta) pero sin bloquear el event loop.
 */
public interface InvokeLambdaUseCase {

    Uni<LambdaInvocationResult> invoke(InvokeLambdaCommand command);

    /** @param alias alias logico de la funcion; @param payload JSON crudo para el handler */
    record InvokeLambdaCommand(String alias, String payload) {
    }
}
