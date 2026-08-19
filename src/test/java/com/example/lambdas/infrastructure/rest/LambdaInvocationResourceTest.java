package com.example.lambdas.infrastructure.rest;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.example.lambdas.domain.model.LambdaInvocation;

import com.example.lambdas.domain.model.LambdaInvocationResult;
import com.example.lambdas.domain.port.out.LambdaInvokerPort;

import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.smallrye.mutiny.Uni;

/**
 * Test de la capa REST con el puerto de salida sustituido por un mock:
 * comprueba el cableado CDI, la serializacion y el mapeo de errores a HTTP.
 */
@QuarkusTest
class LambdaInvocationResourceTest {

    @InjectMock
    LambdaInvokerPort lambdaInvokerPort;

    @Test
    @DisplayName("POST invoca la lambda y devuelve su payload como JSON")
    void invokeReturnsPayload() {
        when(lambdaInvokerPort.invoke(any())).thenReturn(Uni.createFrom()
                .item(new LambdaInvocationResult("echo", 200, "{\"message\":\"hola\"}", null, "$LATEST")));

        given()
                .contentType(ContentType.JSON)
                .body("{\"name\":\"carlos\"}")
                .when().post("/api/v1/lambdas/echo/invocations")
                .then()
                .statusCode(200)
                .body("alias", equalTo("echo"))
                .body("statusCode", equalTo(200))
                .body("executedVersion", equalTo("$LATEST"))
                .body("payload.message", equalTo("hola"));
    }

    @Test
    @DisplayName("POST a un alias no configurado devuelve 404")
    void unknownAliasReturns404() {
        given()
                .contentType(ContentType.JSON)
                .body("{}")
                .when().post("/api/v1/lambdas/inexistente/invocations")
                .then()
                .statusCode(404)
                .body("code", equalTo("LAMBDA_NOT_CONFIGURED"));
    }

    @Test
    @DisplayName("un error del handler se traduce a 502")
    void functionErrorReturns502() {
        when(lambdaInvokerPort.invoke(any())).thenReturn(Uni.createFrom()
                .item(new LambdaInvocationResult("echo", 200, "{\"errorMessage\":\"boom\"}", "Unhandled", "$LATEST")));

        given()
                .contentType(ContentType.JSON)
                .body("{}")
                .when().post("/api/v1/lambdas/echo/invocations")
                .then()
                .statusCode(502)
                .body("code", equalTo("LAMBDA_EXECUTION_ERROR"))
                .body("message", containsString("Unhandled"));
    }

    @Test
    @DisplayName("una lambda que no responde a tiempo devuelve 504")
    void timeoutReturns504() {
        when(lambdaInvokerPort.invoke(any())).thenReturn(Uni.createFrom().nothing());

        given()
                .contentType(ContentType.JSON)
                .body("{}")
                .when().post("/api/v1/lambdas/echo/invocations")
                .then()
                .statusCode(504)
                .body("code", equalTo("LAMBDA_TIMEOUT"));
    }

    @Test
    @DisplayName("una peticion sin body invoca la lambda con un evento vacio {}")
    void invocationWithoutBodyUsesEmptyJson() {
        when(lambdaInvokerPort.invoke(any())).thenReturn(Uni.createFrom()
                .item(new LambdaInvocationResult("echo", 200, "{\"ok\":true}", null, "$LATEST")));

        given()
                .when().post("/api/v1/lambdas/echo/invocations")
                .then()
                .statusCode(200)
                .body("statusCode", equalTo(200));

        ArgumentCaptor<LambdaInvocation> captor = ArgumentCaptor.forClass(LambdaInvocation.class);
        verify(lambdaInvokerPort).invoke(captor.capture());
        assertEquals("{}", captor.getValue().payload());
    }

    @Test
    @DisplayName("una lambda que no devuelve nada responde 200 con payload null")
    void lambdaWithoutResponseBodyReturnsNullPayload() {
        when(lambdaInvokerPort.invoke(any())).thenReturn(Uni.createFrom()
                .item(new LambdaInvocationResult("echo", 200, null, null, "$LATEST")));

        given()
                .when().post("/api/v1/lambdas/echo/invocations")
                .then()
                .statusCode(200)
                .body("alias", equalTo("echo"))
                .body("payload", equalTo(null));
    }

    @Test
    @DisplayName("GET lista el catalogo configurado")
    void listsConfiguredFunctions() {
        given()
                .when().get("/api/v1/lambdas")
                .then()
                .statusCode(200)
                .body("alias", hasItem("echo"))
                .body("alias", hasItem("greeting"));
    }
}
