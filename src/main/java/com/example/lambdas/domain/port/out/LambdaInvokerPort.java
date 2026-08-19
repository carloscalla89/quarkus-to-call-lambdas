package com.example.lambdas.domain.port.out;

import com.example.lambdas.domain.model.LambdaInvocation;
import com.example.lambdas.domain.model.LambdaInvocationResult;

import io.smallrye.mutiny.Uni;

/**
 * Puerto de salida hacia el proveedor de funciones. El dominio no sabe que detras hay
 * un AWS SDK: solo pide una invocacion y recibe un {@link Uni} con el resultado.
 */
public interface LambdaInvokerPort {

    Uni<LambdaInvocationResult> invoke(LambdaInvocation invocation);
}
