package com.example.lambdas.domain.port.out;

import java.util.List;
import java.util.Optional;

import com.example.lambdas.domain.model.LambdaFunction;

/**
 * Puerto de salida para resolver el alias logico al nombre fisico de la funcion en AWS.
 * La implementacion vive en infraestructura (configuracion), no en el dominio.
 */
public interface LambdaFunctionCatalogPort {

    Optional<LambdaFunction> findByAlias(String alias);

    List<LambdaFunction> findAll();
}
