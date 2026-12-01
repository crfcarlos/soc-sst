package br.com.soc.sst.infrastructure.web;

import br.com.soc.sst.application.port.in.ConsultarEntregasEpiUseCase;
import br.com.soc.sst.application.port.in.RegistrarEntregaEpiUseCase;
import br.com.soc.sst.application.port.in.RegistrarEntregaEpiUseCase.EntregaEpiResultado;
import br.com.soc.sst.application.port.in.RegistrarEntregaEpiUseCase.RegistrarEntregaEpiCommand;
import br.com.soc.sst.infrastructure.web.dto.EntregaEpiResponse;
import br.com.soc.sst.infrastructure.web.dto.RegistrarEntregaEpiRequest;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.net.URI;
import java.util.List;

/**
 * Adaptador de entrada REST para registro e consulta de entregas de EPI.
 * Protegido via Jakarta Security (@RolesAllowed) + MicroProfile JWT.
 */
@Path("/epis/entregas")
@RequestScoped
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class EpiEntregaResource {

    private RegistrarEntregaEpiUseCase registrarEntregaEpiUseCase;
    private ConsultarEntregasEpiUseCase consultarEntregasEpiUseCase;

    public EpiEntregaResource() {
        // Construtor público sem argumentos exigido por RESTEasy / proxies CDI
    }

    @Inject
    public EpiEntregaResource(
            RegistrarEntregaEpiUseCase registrarEntregaEpiUseCase,
            ConsultarEntregasEpiUseCase consultarEntregasEpiUseCase
    ) {
        this.registrarEntregaEpiUseCase = registrarEntregaEpiUseCase;
        this.consultarEntregasEpiUseCase = consultarEntregasEpiUseCase;
    }

    /**
     * Registra uma entrega de EPI após validar que o colaborador está apto com ASO válido.
     * Códigos HTTP: 201 Created, 400 Bad Request, 401 Unauthorized, 404 Not Found, 422 Unprocessable Entity.
     */
    @POST
    @RolesAllowed({"SST_USER", "SST_ADMIN"})
    public Response registrarEntrega(@Valid RegistrarEntregaEpiRequest request, @Context UriInfo uriInfo) {
        if (request == null) {
            throw new IllegalArgumentException("Corpo da requisição para entrega de EPI é obrigatório.");
        }

        EntregaEpiResultado resultado = registrarEntregaEpiUseCase.registrar(
                new RegistrarEntregaEpiCommand(request.matriculaColaborador(), request.epiId())
        );

        URI location = uriInfo.getAbsolutePathBuilder()
                .path(resultado.entrega().getMatriculaColaborador())
                .build();

        return Response.created(location)
                .entity(EntregaEpiResponse.from(resultado))
                .build();
    }

    /**
     * Lista o histórico de entregas de EPI para a matrícula informada.
     */
    @GET
    @Path("/{matricula}")
    @RolesAllowed({"SST_USER", "SST_ADMIN"})
    public Response listarEntregasPorMatricula(@PathParam("matricula") String matricula) {
        List<EntregaEpiResponse> entregas = consultarEntregasEpiUseCase.listarPorMatricula(matricula)
                .stream()
                .map(EntregaEpiResponse::from)
                .toList();

        return Response.ok(entregas).build();
    }
}
