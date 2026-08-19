package com.example.lambdas.infrastructure.rest.mapper;

import com.example.lambdas.domain.model.LambdaFunction;
import com.example.lambdas.domain.model.LambdaInvocationResult;
import com.example.lambdas.infrastructure.rest.dto.InvocationResponse;
import com.example.lambdas.infrastructure.rest.dto.LambdaFunctionResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.NullNode;
import com.fasterxml.jackson.databind.node.TextNode;

import com.example.lambdas.infrastructure.rest.exception.InvalidPayloadException;

import jakarta.enterprise.context.ApplicationScoped;

/** Traduce entre modelos de dominio y DTOs de transporte. */
@ApplicationScoped
public class LambdaRestMapper {

    private static final String EMPTY_JSON = "{}";

    private final ObjectMapper objectMapper;

    public LambdaRestMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public InvocationResponse toResponse(LambdaInvocationResult result) {
        return new InvocationResponse(
                result.alias(),
                result.statusCode(),
                result.executedVersion(),
                toJsonNode(result.payload()));
    }

    public LambdaFunctionResponse toResponse(LambdaFunction function) {
        return new LambdaFunctionResponse(
                function.alias(),
                function.name(),
                function.qualifierOpt().orElse("$LATEST"),
                function.timeout().toMillis());
    }

    /**
     * Normaliza el body de la peticion al payload que recibira la lambda.
     *
     * <p>El body es opcional: las funciones que no esperan evento se invocan sin cuerpo y
     * reciben {@code {}}. Leemos el body como texto en crudo (y no como {@link JsonNode})
     * para que una peticion sin cuerpo no dependa del Content-Type que mande el cliente.</p>
     */
    public String toPayload(String rawBody) {
        if (rawBody == null || rawBody.isBlank()) {
            return EMPTY_JSON;
        }
        try {
            JsonNode node = objectMapper.readTree(rawBody);
            return node.isNull() ? EMPTY_JSON : node.toString();
        } catch (JsonProcessingException e) {
            throw new InvalidPayloadException(
                    "El body de la peticion debe ser JSON valido u omitirse por completo: " + e.getOriginalMessage());
        }
    }

    /** Una Lambda puede devolver texto plano: en ese caso no forzamos el parseo. */
    private JsonNode toJsonNode(String raw) {
        if (raw == null || raw.isBlank()) {
            return NullNode.getInstance();
        }
        try {
            return objectMapper.readTree(raw);
        } catch (JsonProcessingException e) {
            return TextNode.valueOf(raw);
        }
    }
}
