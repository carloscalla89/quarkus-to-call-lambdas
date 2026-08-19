package com.example.lambdas.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.example.lambdas.domain.exception.LambdaExecutionException;
import com.example.lambdas.domain.exception.LambdaFunctionNotFoundException;
import com.example.lambdas.domain.exception.LambdaTimeoutException;
import com.example.lambdas.domain.model.LambdaFunction;
import com.example.lambdas.domain.model.LambdaInvocationResult;
import com.example.lambdas.domain.port.in.InvokeLambdaUseCase.InvokeLambdaCommand;
import com.example.lambdas.domain.port.out.LambdaFunctionCatalogPort;
import com.example.lambdas.domain.port.out.LambdaInvokerPort;

import io.smallrye.mutiny.Uni;

/** Test del caso de uso aislado: sin CDI, sin AWS, solo dominio + mocks de puertos. */
class InvokeLambdaServiceTest {

    private static final LambdaFunction ECHO =
            new LambdaFunction("echo", "echo-function", null, Duration.ofMillis(200));

    private LambdaFunctionCatalogPort catalog;
    private LambdaInvokerPort invoker;
    private InvokeLambdaService service;

    @BeforeEach
    void setUp() {
        catalog = mock(LambdaFunctionCatalogPort.class);
        invoker = mock(LambdaInvokerPort.class);
        service = new InvokeLambdaService(catalog, invoker);
    }

    @Test
    @DisplayName("devuelve el resultado cuando la lambda responde correctamente")
    void invokesSuccessfully() {
        when(catalog.findByAlias("echo")).thenReturn(Optional.of(ECHO));
        when(invoker.invoke(any())).thenReturn(Uni.createFrom()
                .item(new LambdaInvocationResult("echo", 200, "{\"ok\":true}", null, "$LATEST")));

        LambdaInvocationResult result = service.invoke(new InvokeLambdaCommand("echo", "{}"))
                .await().atMost(Duration.ofSeconds(2));

        assertEquals(200, result.statusCode());
        assertEquals("{\"ok\":true}", result.payload());
    }

    @Test
    @DisplayName("falla si el alias no esta en el catalogo")
    void failsOnUnknownAlias() {
        when(catalog.findByAlias("nope")).thenReturn(Optional.empty());

        assertThrows(LambdaFunctionNotFoundException.class,
                () -> service.invoke(new InvokeLambdaCommand("nope", "{}"))
                        .await().atMost(Duration.ofSeconds(2)));
    }

    @Test
    @DisplayName("convierte el functionError de AWS en excepcion de dominio")
    void failsOnFunctionError() {
        when(catalog.findByAlias("echo")).thenReturn(Optional.of(ECHO));
        when(invoker.invoke(any())).thenReturn(Uni.createFrom()
                .item(new LambdaInvocationResult("echo", 200, "{\"errorMessage\":\"boom\"}", "Unhandled", "$LATEST")));

        assertThrows(LambdaExecutionException.class,
                () -> service.invoke(new InvokeLambdaCommand("echo", "{}"))
                        .await().atMost(Duration.ofSeconds(2)));
    }

    @Test
    @DisplayName("aplica el timeout configurado por funcion")
    void failsOnTimeout() {
        when(catalog.findByAlias("echo")).thenReturn(Optional.of(ECHO));
        when(invoker.invoke(any())).thenReturn(Uni.createFrom().nothing());

        assertThrows(LambdaTimeoutException.class,
                () -> service.invoke(new InvokeLambdaCommand("echo", "{}"))
                        .await().atMost(Duration.ofSeconds(3)));
    }
}
