package br.com.soc.sst.infrastructure.web;

import br.com.soc.sst.application.port.in.GerenciarEpiUseCase;
import br.com.soc.sst.application.port.in.GerenciarEpiUseCase.AtualizarEpiCommand;
import br.com.soc.sst.application.port.in.GerenciarEpiUseCase.CriarEpiCommand;
import br.com.soc.sst.domain.model.Epi;
import br.com.soc.sst.infrastructure.web.dto.AtualizarEpiRequest;
import br.com.soc.sst.infrastructure.web.dto.CriarEpiRequest;
import br.com.soc.sst.infrastructure.web.dto.EpiResponse;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * Adaptador de entrada REST para CRUD de EPIs (MySQL) com inativação lógica
 * e reativação restritas exclusivamente ao perfil SST_ADMIN (conformidade NR-6).
 */
@Path("/epis")
@RequestScoped
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class EpiResource {

    private GerenciarEpiUseCase gerenciarEpiUseCase;

    public EpiResource() {
        // Construtor público sem argumentos exigido por RESTEasy / proxies CDI
    }

    @Inject
    public EpiResource(GerenciarEpiUseCase gerenciarEpiUseCase) {
        this.gerenciarEpiUseCase = gerenciarEpiUseCase;
    }

    @GET
    @RolesAllowed({"SST_USER", "SST_ADMIN"})
    public Response listarTodos(@QueryParam("apenasAtivos") Boolean apenasAtivos) {
        List<EpiResponse> lista = gerenciarEpiUseCase.listarTodos(apenasAtivos)
                .stream()
                .map(EpiResponse::from)
                .toList();
        return Response.ok(lista).build();
    }

    @GET
    @Path("/{id: [0-9a-fA-F\\-]+}")
    @RolesAllowed({"SST_USER", "SST_ADMIN"})
    public Response buscarPorId(@PathParam("id") UUID id) {
        Epi epi = gerenciarEpiUseCase.buscarPorId(id);
        return Response.ok(EpiResponse.from(epi)).build();
    }

    @POST
    @RolesAllowed({"SST_USER", "SST_ADMIN"})
    public Response criar(@Valid CriarEpiRequest request, @Context UriInfo uriInfo) {
        if (request == null) {
            throw new IllegalArgumentException("Corpo da requisição do EPI é obrigatório.");
        }
        Epi criado = gerenciarEpiUseCase.criar(new CriarEpiCommand(
                request.codigo(),
                request.descricao(),
                request.ca(),
                request.isAtivoOuPadrao()
        ));

        URI location = uriInfo.getAbsolutePathBuilder()
                .path(criado.getId().toString())
                .build();

        return Response.created(location)
                .entity(EpiResponse.from(criado))
                .build();
    }

    /**
     * Atualiza apenas descrição e CA do EPI; alteração de status (ativo/inativo)
     * é isolada nos endpoints exclusivos de SST_ADMIN.
     */
    @PUT
    @Path("/{id: [0-9a-fA-F\\-]+}")
    @RolesAllowed({"SST_USER", "SST_ADMIN"})
    public Response atualizar(@PathParam("id") UUID id, @Valid AtualizarEpiRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Corpo da requisição para atualização do EPI é obrigatório.");
        }
        Epi atualizado = gerenciarEpiUseCase.atualizar(
                new AtualizarEpiCommand(id, request.descricao(), request.ca())
        );
        return Response.ok(EpiResponse.from(atualizado)).build();
    }

    /**
     * Inativação lógica (soft delete) restrita exclusivamente a SST_ADMIN.
     */
    @DELETE
    @Path("/{id: [0-9a-fA-F\\-]+}")
    @RolesAllowed({"SST_ADMIN"})
    public Response inativar(@PathParam("id") UUID id) {
        Epi inativado = gerenciarEpiUseCase.inativar(id);
        return Response.ok(EpiResponse.from(inativado)).build();
    }

    /**
     * Reativação de EPI inativo restrita exclusivamente a SST_ADMIN.
     */
    @PATCH
    @Path("/{id: [0-9a-fA-F\\-]+}/reativar")
    @RolesAllowed({"SST_ADMIN"})
    public Response reativar(@PathParam("id") UUID id) {
        Epi reativado = gerenciarEpiUseCase.reativar(id);
        return Response.ok(EpiResponse.from(reativado)).build();
    }
}
