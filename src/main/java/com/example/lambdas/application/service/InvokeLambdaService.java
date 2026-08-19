package com.example.lambdas.application.service;

import java.time.Duration;

import org.jboss.logging.Logger;

import com.example.lambdas.domain.exception.LambdaExecutionException;
import com.example.lambdas.domain.exception.LambdaFunctionNotFoundException;
import com.example.lambdas.domain.exception.LambdaTimeoutException;
import com.example.lambdas.domain.model.LambdaFunction;
import com.example.lambdas.domain.model.LambdaInvocation;
import com.example.lambdas.domain.model.LambdaInvocationResult;
import com.example.lambdas.domain.port.in.InvokeLambdaUseCase;
import com.example.lambdas.domain.port.out.LambdaFunctionCatalogPort;
import com.example.lambdas.domain.port.out.LambdaInvokerPort;

import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Caso de uso principal: resuelve el alias, delega la invocacion en el puerto de salida,
 * aplica el timeout de negocio y traduce el error funcional de AWS a una excepcion de dominio.
 */
@ApplicationScoped
public class InvokeLambdaService implements InvokeLambdaUseCase {

    private static final Logger LOG = Logger.getLogger(InvokeLambdaService.class);

    private final LambdaFunctionCatalogPort catalog;
    private final LambdaInvokerPort invoker;

    public InvokeLambdaService(LambdaFunctionCatalogPort catalog, LambdaInvokerPort invoker) {
        this.catalog = catalog;
        this.invoker = invoker;
    }

    @Override
    public Uni<LambdaInvocationResult> invoke(InvokeLambdaCommand command) {
        return Uni.createFrom().item(() -> resolve(command.alias()))
                .flatMap(function -> invokeWithTimeout(function, command.payload()))
                .onItem().invoke(this::failOnFunctionError);
    }

    private LambdaFunction resolve(String alias) {
        return catalog.findByAlias(alias)
                .orElseThrow(() -> new LambdaFunctionNotFoundException(alias));
    }

    private Uni<LambdaInvocationResult> invokeWithTimeout(LambdaFunction function, String payload) {
        Duration timeout = function.timeout();
        LOG.debugf("Invocando lambda alias=%s name=%s qualifier=%s timeout=%sms",
                function.alias(), function.name(), function.qualifierOpt().orElse("$LATEST"), timeout.toMillis());

        return invoker.invoke(new LambdaInvocation(function, payload))
                .ifNoItem().after(timeout)
                .failWith(() -> new LambdaTimeoutException(function.alias(), timeout));
    }

    private void failOnFunctionError(LambdaInvocationResult result) {
        if (result.hasFunctionError()) {
            throw new LambdaExecutionException(result);
        }
    }
}
