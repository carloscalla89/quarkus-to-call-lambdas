package com.example.lambdas.infrastructure.rest.exception;

/** El body recibido no es JSON valido. Es un problema de transporte, no de dominio. */
public class InvalidPayloadException extends RuntimeException {

    public InvalidPayloadException(String message) {
        super(message);
    }
}
