package com.example.lambdas.infrastructure.rest.exception;

import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.RestResponse;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import com.example.lambdas.domain.exception.LambdaExecutionException;
import com.example.lambdas.domain.exception.LambdaFunctionNotFoundException;
import com.example.lambdas.domain.exception.LambdaInvocationException;
import com.example.lambdas.domain.exception.LambdaTimeoutException;
import com.example.lambdas.infrastructure.rest.dto.ErrorResponse;

/** Traduce las excepciones de dominio a codigos HTTP; el dominio no conoce JAX-RS. */
public class LambdaExceptionMappers {

    private static final Logger LOG = Logger.getLogger(LambdaExceptionMappers.class);

    @ServerExceptionMapper
    public RestResponse<ErrorResponse> invalidPayload(InvalidPayloadException e) {
        return RestResponse.status(RestResponse.Status.BAD_REQUEST,
                ErrorResponse.of("INVALID_PAYLOAD", e.getMessage()));
    }

    @ServerExceptionMapper
    public RestResponse<ErrorResponse> notFound(LambdaFunctionNotFoundException e) {
        return RestResponse.status(RestResponse.Status.NOT_FOUND,
                ErrorResponse.of("LAMBDA_NOT_CONFIGURED", e.getMessage()));
    }

    /** La funcion respondio, pero su handler fallo: es un 502 (upstream defectuoso). */
    @ServerExceptionMapper
    public RestResponse<ErrorResponse> executionFailed(LambdaExecutionException e) {
        LOG.warnf("Error funcional en lambda: %s", e.getMessage());
        return RestResponse.status(RestResponse.Status.BAD_GATEWAY,
                ErrorResponse.of("LAMBDA_EXECUTION_ERROR", e.getMessage()));
    }

    @ServerExceptionMapper
    public RestResponse<ErrorResponse> timeout(LambdaTimeoutException e) {
        LOG.warnf("Timeout invocando lambda: %s", e.getMessage());
        return RestResponse.status(RestResponse.Status.GATEWAY_TIMEOUT,
                ErrorResponse.of("LAMBDA_TIMEOUT", e.getMessage()));
    }

    @ServerExceptionMapper
    public RestResponse<ErrorResponse> invocationFailed(LambdaInvocationException e) {
        LOG.errorf(e, "Fallo de transporte invocando lambda alias=%s", e.getAlias());
        return RestResponse.status(RestResponse.Status.SERVICE_UNAVAILABLE,
                ErrorResponse.of("LAMBDA_UNAVAILABLE", e.getMessage()));
    }
}
