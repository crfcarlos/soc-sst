package br.com.soc.sst.infrastructure.web;

import br.com.soc.sst.application.port.in.ConsultarColaboradorUseCase;
import br.com.soc.sst.application.port.in.ConsultarColaboradorUseCase.ColaboradorAptidao;
import br.com.soc.sst.application.port.in.GerenciarColaboradorUseCase;
import br.com.soc.sst.application.port.in.GerenciarColaboradorUseCase.AtualizarColaboradorCommand;
import br.com.soc.sst.application.port.in.GerenciarColaboradorUseCase.CriarColaboradorCommand;
import br.com.soc.sst.infrastructure.web.dto.AtualizarColaboradorRequest;
import br.com.soc.sst.infrastructure.web.dto.ColaboradorResponse;
import br.com.soc.sst.infrastructure.web.dto.CriarColaboradorRequest;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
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
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.net.URI;
import java.util.List;

/**
 * Adaptador de entrada REST para CRUD de colaboradores (MySQL) com exclusão lógica
 * restrita a SST_ADMIN e proteção via Jakarta Security (@RolesAllowed) + MicroProfile JWT.
 */
@Path("/colaboradores")
@RequestScoped
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class ColaboradorResource {

    private ConsultarColaboradorUseCase consultarColaboradorUseCase;
    private GerenciarColaboradorUseCase gerenciarColaboradorUseCase;
    private JsonWebToken jwt;

    public ColaboradorResource() {
        // Construtor público sem argumentos exigido por RESTEasy / proxies CDI
    }

    @Inject
    public ColaboradorResource(
            ConsultarColaboradorUseCase consultarColaboradorUseCase,
            GerenciarColaboradorUseCase gerenciarColaboradorUseCase,
            JsonWebToken jwt
    ) {
        this.consultarColaboradorUseCase = consultarColaboradorUseCase;
        this.gerenciarColaboradorUseCase = gerenciarColaboradorUseCase;
        this.jwt = jwt;
    }

    @GET
    @RolesAllowed({"SST_USER", "SST_ADMIN"})
    public Response listarTodos(@QueryParam("apenasAtivos") Boolean apenasAtivos) {
        List<ColaboradorResponse> lista = gerenciarColaboradorUseCase.listarTodos(apenasAtivos)
                .stream()
                .map(ColaboradorResponse::from)
                .toList();
        return withPrincipalHeader(Response.ok(lista)).build();
    }

    @GET
    @Path("/{matricula}")
    @RolesAllowed({"SST_USER", "SST_ADMIN"})
    public Response consultarPorMatricula(
            @PathParam("matricula") String matricula,
            @QueryParam("exigirApto") @DefaultValue("false") boolean exigirApto
    ) {
        ColaboradorAptidao resultado = exigirApto
                ? consultarColaboradorUseCase.consultarVerificandoAptidao(matricula)
                : consultarColaboradorUseCase.consultarPorMatricula(matricula);

        return withPrincipalHeader(Response.ok(ColaboradorResponse.from(resultado))).build();
    }

    @POST
    @RolesAllowed({"SST_USER", "SST_ADMIN"})
    public Response criar(@Valid CriarColaboradorRequest request, @Context UriInfo uriInfo) {
        if (request == null) {
            throw new IllegalArgumentException("Corpo da requisição de colaborador é obrigatório.");
        }

        ColaboradorAptidao criado = gerenciarColaboradorUseCase.criar(
                new CriarColaboradorCommand(
                        request.matricula(),
                        request.nome(),
                        request.cargo(),
                        request.dataValidadeAso(),
                        request.isAtivoOuPadrao()
                )
        );

        URI location = uriInfo.getAbsolutePathBuilder()
                .path(criado.colaborador().getMatricula())
                .build();

        return withPrincipalHeader(Response.created(location).entity(ColaboradorResponse.from(criado))).build();
    }

    @PUT
    @Path("/{matricula}")
    @RolesAllowed({"SST_USER", "SST_ADMIN"})
    public Response atualizar(
            @PathParam("matricula") String matricula,
            @Valid AtualizarColaboradorRequest request
    ) {
        if (request == null) {
            throw new IllegalArgumentException("Corpo da requisição para atualização é obrigatório.");
        }

        ColaboradorAptidao atualizado = gerenciarColaboradorUseCase.atualizar(
                new AtualizarColaboradorCommand(
                        matricula,
                        request.nome(),
                        request.cargo(),
                        request.dataValidadeAso(),
                        request.ativo()
                )
        );

        return withPrincipalHeader(Response.ok(ColaboradorResponse.from(atualizado))).build();
    }

    /**
     * Exclusão lógica (soft delete) restrita exclusivamente ao perfil SST_ADMIN:
     * inativa o colaborador no MySQL preservando todo o histórico legal de SST e EPIs.
     */
    @DELETE
    @Path("/{matricula}")
    @RolesAllowed({"SST_ADMIN"})
    public Response inativar(@PathParam("matricula") String matricula) {
        ColaboradorAptidao inativado = gerenciarColaboradorUseCase.inativar(matricula);
        return withPrincipalHeader(Response.ok(ColaboradorResponse.from(inativado))).build();
    }

    /**
     * Reativação de colaborador inativo restrita exclusivamente ao perfil SST_ADMIN.
     */
    @PATCH
    @Path("/{matricula}/reativar")
    @RolesAllowed({"SST_ADMIN"})
    public Response reativar(@PathParam("matricula") String matricula) {
        ColaboradorAptidao reativado = gerenciarColaboradorUseCase.reativar(matricula);
        return withPrincipalHeader(Response.ok(ColaboradorResponse.from(reativado))).build();
    }

    private Response.ResponseBuilder withPrincipalHeader(Response.ResponseBuilder builder) {
        if (jwt != null && jwt.getName() != null) {
            builder.header("X-Authenticated-Principal", jwt.getName());
        }
        return builder;
    }
}
