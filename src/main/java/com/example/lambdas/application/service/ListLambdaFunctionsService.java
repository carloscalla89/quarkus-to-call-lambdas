package com.example.lambdas.application.service;

import java.util.List;

import com.example.lambdas.domain.model.LambdaFunction;
import com.example.lambdas.domain.port.in.ListLambdaFunctionsUseCase;
import com.example.lambdas.domain.port.out.LambdaFunctionCatalogPort;

import jakarta.enterprise.context.ApplicationScoped;

/** Caso de uso de consulta del catalogo de funciones invocables. */
@ApplicationScoped
public class ListLambdaFunctionsService implements ListLambdaFunctionsUseCase {

    private final LambdaFunctionCatalogPort catalog;

    public ListLambdaFunctionsService(LambdaFunctionCatalogPort catalog) {
        this.catalog = catalog;
    }

    @Override
    public List<LambdaFunction> listAvailableFunctions() {
        return catalog.findAll();
    }
}
