package com.example.lambdas.infrastructure.aws;

import org.jboss.logging.Logger;

import com.example.lambdas.domain.exception.LambdaInvocationException;
import com.example.lambdas.domain.model.LambdaFunction;
import com.example.lambdas.domain.model.LambdaInvocation;
import com.example.lambdas.domain.model.LambdaInvocationResult;
import com.example.lambdas.domain.port.out.LambdaInvokerPort;

import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.lambda.LambdaAsyncClient;
import software.amazon.awssdk.services.lambda.model.InvocationType;
import software.amazon.awssdk.services.lambda.model.InvokeRequest;
import software.amazon.awssdk.services.lambda.model.InvokeResponse;
import software.amazon.awssdk.services.lambda.model.LogType;
import software.amazon.awssdk.services.lambda.model.ResourceNotFoundException;

/**
 * Adaptador de salida sobre el AWS SDK v2.
 *
 * <p>Usa {@link LambdaAsyncClient} (transporte netty-nio) y envuelve el
 * {@code CompletableFuture} resultante en un {@link Uni}: el hilo de I/O de Vert.x queda
 * libre mientras AWS procesa, aunque para el cliente REST la llamada sea sincrona.</p>
 */
@ApplicationScoped
public class AwsLambdaInvokerAdapter implements LambdaInvokerPort {

    private static final Logger LOG = Logger.getLogger(AwsLambdaInvokerAdapter.class);

    private final LambdaAsyncClient lambdaClient;

    public AwsLambdaInvokerAdapter(LambdaAsyncClient lambdaClient) {
        this.lambdaClient = lambdaClient;
    }

    @Override
    public Uni<LambdaInvocationResult> invoke(LambdaInvocation invocation) {
        LambdaFunction function = invocation.function();

        // Uni diferido: la llamada a AWS no arranca hasta que alguien se suscribe.
        return Uni.createFrom().completionStage(() -> lambdaClient.invoke(toAwsRequest(invocation)))
                .map(response -> toDomain(function, response))
                .onItem().invoke(result -> LOG.debugf("Lambda alias=%s respondio status=%d error=%s",
                        result.alias(), result.statusCode(), result.functionError()))
                .onFailure().transform(throwable -> toDomainFailure(function, throwable));
    }

    private InvokeRequest toAwsRequest(LambdaInvocation invocation) {
        LambdaFunction function = invocation.function();
        InvokeRequest.Builder builder = InvokeRequest.builder()
                .functionName(function.name())
                // RequestResponse = invocacion sincrona: esperamos el payload de vuelta.
                .invocationType(InvocationType.REQUEST_RESPONSE)
                .logType(LogType.NONE)
                .payload(SdkBytes.fromUtf8String(invocation.payload()));

        function.qualifierOpt().ifPresent(builder::qualifier);
        return builder.build();
    }

    private LambdaInvocationResult toDomain(LambdaFunction function, InvokeResponse response) {
        String payload = response.payload() == null ? null : response.payload().asUtf8String();
        return new LambdaInvocationResult(
                function.alias(),
                response.statusCode() == null ? 0 : response.statusCode(),
                payload,
                response.functionError(),
                response.executedVersion());
    }

    private Throwable toDomainFailure(LambdaFunction function, Throwable throwable) {
        Throwable cause = throwable instanceof java.util.concurrent.CompletionException && throwable.getCause() != null
                ? throwable.getCause()
                : throwable;

        if (cause instanceof ResourceNotFoundException) {
            return new LambdaInvocationException(function.alias(),
                    "La funcion '" + function.name() + "' no existe en el proveedor", cause);
        }
        return new LambdaInvocationException(function.alias(),
                "Fallo al invocar la funcion '" + function.name() + "': " + cause.getMessage(), cause);
    }
}
