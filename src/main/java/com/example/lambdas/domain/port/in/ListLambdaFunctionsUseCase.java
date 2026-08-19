package com.example.lambdas.domain.port.in;

import java.util.List;

import com.example.lambdas.domain.model.LambdaFunction;

/** Puerto de entrada: consultar que funciones puede invocar esta aplicacion. */
public interface ListLambdaFunctionsUseCase {

    List<LambdaFunction> listAvailableFunctions();
}
