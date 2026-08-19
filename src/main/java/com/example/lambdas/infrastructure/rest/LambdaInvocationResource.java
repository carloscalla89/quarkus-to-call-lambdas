package com.example.lambdas.infrastructure.rest;

import java.util.List;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import com.example.lambdas.domain.port.in.InvokeLambdaUseCase;
import com.example.lambdas.domain.port.in.InvokeLambdaUseCase.InvokeLambdaCommand;
import com.example.lambdas.domain.port.in.ListLambdaFunctionsUseCase;
import com.example.lambdas.infrastructure.rest.dto.InvocationResponse;
import com.example.lambdas.infrastructure.rest.dto.LambdaFunctionResponse;
import com.example.lambdas.infrastructure.rest.mapper.LambdaRestMapper;
import io.smallrye.mutiny.Uni;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

/**
 * Adaptador de entrada REST. Solo conoce los puertos de entrada del dominio: no importa
 * ni el SDK de AWS ni las clases de configuracion.
 */
@Path("/api/v1/lambdas")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Lambdas", description = "Invocacion sincrona de funciones AWS Lambda")
public class LambdaInvocationResource {

    private final InvokeLambdaUseCase invokeLambdaUseCase;
    private final ListLambdaFunctionsUseCase listLambdaFunctionsUseCase;
    private final LambdaRestMapper mapper;

    public LambdaInvocationResource(InvokeLambdaUseCase invokeLambdaUseCase,
            ListLambdaFunctionsUseCase listLambdaFunctionsUseCase,
            LambdaRestMapper mapper) {
        this.invokeLambdaUseCase = invokeLambdaUseCase;
        this.listLambdaFunctionsUseCase = listLambdaFunctionsUseCase;
        this.mapper = mapper;
    }

    @GET
    @Operation(summary = "Lista las funciones Lambda configuradas")
    public List<LambdaFunctionResponse> listFunctions() {
        return listLambdaFunctionsUseCase.listAvailableFunctions().stream()
                .map(mapper::toResponse)
                .toList();
    }

    /**
     * Devolver un {@link Uni} hace que Quarkus REST libere el hilo de I/O mientras espera
     * a AWS; el cliente HTTP sigue viendo una unica peticion-respuesta sincrona.
     */
    @POST
    @Path("/{alias}/invocations")
    // WILDCARD ademas de JSON: hay funciones que no reciben evento y se invocan sin body.
    // Muchos clientes mandan en ese caso un Content-Type por defecto distinto de JSON y,
    // con @Consumes estricto, la peticion moriria con un 415 antes de llegar al recurso.
    @Consumes({ MediaType.APPLICATION_JSON, MediaType.WILDCARD })
    @Operation(summary = "Invoca la funcion en modo RequestResponse y devuelve su payload",
            description = "El body es opcional: si se omite, la lambda recibe el evento vacio {}")
    public Uni<InvocationResponse> invoke(@PathParam("alias") String alias, String body) {
        return invokeLambdaUseCase
                .invoke(new InvokeLambdaCommand(alias, mapper.toPayload(body)))
                .map(mapper::toResponse);
    }
}
