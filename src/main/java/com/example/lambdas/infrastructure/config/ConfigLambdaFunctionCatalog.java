package com.example.lambdas.infrastructure.config;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.example.lambdas.domain.model.LambdaFunction;
import com.example.lambdas.domain.port.out.LambdaFunctionCatalogPort;

import jakarta.enterprise.context.ApplicationScoped;

/**
 * Adaptador de salida que resuelve el catalogo desde la configuracion de Quarkus,
 * de modo que cambiar de entorno (dev/localstack, prod/AWS) no toca ni dominio ni aplicacion.
 */
@ApplicationScoped
public class ConfigLambdaFunctionCatalog implements LambdaFunctionCatalogPort {

    private final Map<String, LambdaFunction> functionsByAlias;

    public ConfigLambdaFunctionCatalog(LambdaFunctionsConfig config) {
        this.functionsByAlias = config.functions().entrySet().stream()
                .collect(java.util.stream.Collectors.toUnmodifiableMap(
                        Map.Entry::getKey,
                        entry -> toDomain(entry.getKey(), entry.getValue(), config.defaultTimeout())));
    }

    private static LambdaFunction toDomain(String alias,
            LambdaFunctionsConfig.FunctionConfig cfg,
            java.time.Duration defaultTimeout) {
        return new LambdaFunction(
                alias,
                cfg.name(),
                cfg.qualifier().orElse(null),
                cfg.timeout().orElse(defaultTimeout));
    }

    @Override
    public Optional<LambdaFunction> findByAlias(String alias) {
        return alias == null ? Optional.empty() : Optional.ofNullable(functionsByAlias.get(alias));
    }

    @Override
    public List<LambdaFunction> findAll() {
        return functionsByAlias.values().stream()
                .sorted(Comparator.comparing(LambdaFunction::alias))
                .toList();
    }
}
