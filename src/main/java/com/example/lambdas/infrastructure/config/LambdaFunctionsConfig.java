package com.example.lambdas.infrastructure.config;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

/**
 * Catalogo declarativo de funciones invocables.
 *
 * <pre>
 * app.lambda.default-timeout=10s
 * app.lambda.functions.echo.name=echo-function
 * app.lambda.functions.echo.qualifier=PROD
 * app.lambda.functions.echo.timeout=3s
 * </pre>
 */
@ConfigMapping(prefix = "app.lambda")
public interface LambdaFunctionsConfig {

    /** Timeout aplicado a las funciones que no declaran uno propio. */
    @WithDefault("10s")
    Duration defaultTimeout();

    /** Funciones indexadas por alias logico. */
    Map<String, FunctionConfig> functions();

    interface FunctionConfig {

        /** Nombre o ARN de la funcion en AWS. */
        String name();

        /** Version o alias de AWS; si se omite se invoca $LATEST. */
        Optional<String> qualifier();

        /** Timeout especifico de esta funcion. */
        Optional<Duration> timeout();
    }
}
