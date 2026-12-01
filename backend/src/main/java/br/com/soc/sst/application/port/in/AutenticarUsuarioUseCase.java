package br.com.soc.sst.application.port.in;

import br.com.soc.sst.domain.model.UsuarioAutenticado;

import java.time.Instant;

/**
 * Porta de entrada (caso de uso) responsável pela autenticação de usuários
 * via credenciais locais ou fluxo OAuth2 / OIDC e validação de JWT.
 */
public interface AutenticarUsuarioUseCase {

    ResultadoAutenticacao autenticarLocal(AutenticacaoLocalCommand command);

    ResultadoAutenticacao autenticarOAuth2(AutenticacaoOAuth2Command command);

    UsuarioAutenticado validarToken(String token);

    record AutenticacaoLocalCommand(String usuario, String senha) {
    }

    record AutenticacaoOAuth2Command(String authorizationCode, String redirectUri, String idToken) {
    }

    record ResultadoAutenticacao(
            String accessToken,
            String tokenType,
            long expiresInSeconds,
            Instant expiresAt,
            UsuarioAutenticado usuario
    ) {
    }
}
