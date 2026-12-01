package br.com.soc.sst.infrastructure.web;

import br.com.soc.sst.application.port.in.AutenticarUsuarioUseCase;
import br.com.soc.sst.application.port.in.AutenticarUsuarioUseCase.AutenticacaoLocalCommand;
import br.com.soc.sst.application.port.in.AutenticarUsuarioUseCase.AutenticacaoOAuth2Command;
import br.com.soc.sst.application.port.in.AutenticarUsuarioUseCase.ResultadoAutenticacao;
import br.com.soc.sst.infrastructure.web.dto.AuthTokenResponse;
import br.com.soc.sst.infrastructure.web.dto.LoginRequest;
import br.com.soc.sst.infrastructure.web.dto.OAuth2CallbackRequest;
import jakarta.annotation.security.PermitAll;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * Adaptador de entrada REST para autenticação local e callback OAuth2/OIDC.
 */
@Path("/auth")
@ApplicationScoped
@PermitAll
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class AuthResource {

    private AutenticarUsuarioUseCase autenticarUsuarioUseCase;

    public AuthResource() {
        // Construtor público sem argumentos exigido por RESTEasy / proxies CDI
    }

    @Inject
    public AuthResource(AutenticarUsuarioUseCase autenticarUsuarioUseCase) {
        this.autenticarUsuarioUseCase = autenticarUsuarioUseCase;
    }

    @POST
    @Path("/login")
    public Response login(@Valid LoginRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Corpo da requisição de login é obrigatório.");
        }
        ResultadoAutenticacao resultado = autenticarUsuarioUseCase.autenticarLocal(
                new AutenticacaoLocalCommand(request.usuario(), request.senha())
        );
        return Response.ok(AuthTokenResponse.from(resultado)).build();
    }

    @POST
    @Path("/oauth2/callback")
    public Response oauth2Callback(OAuth2CallbackRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Corpo da requisição OAuth2 é obrigatório.");
        }
        ResultadoAutenticacao resultado = autenticarUsuarioUseCase.autenticarOAuth2(
                new AutenticacaoOAuth2Command(request.code(), request.redirectUri(), request.idToken())
        );
        return Response.ok(AuthTokenResponse.from(resultado)).build();
    }
}
