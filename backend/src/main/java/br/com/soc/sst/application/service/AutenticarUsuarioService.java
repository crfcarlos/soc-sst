package br.com.soc.sst.application.service;

import br.com.soc.sst.application.port.in.AutenticarUsuarioUseCase;
import br.com.soc.sst.application.port.out.IdentityProviderPort;
import br.com.soc.sst.application.port.out.TokenProviderPort;
import br.com.soc.sst.domain.exception.AutenticacaoException;
import br.com.soc.sst.domain.model.UsuarioAutenticado;

import java.util.Objects;

/**
 * Serviço de aplicação puro (sem dependências de framework) que orquestra
 * autenticação local, callback OAuth2/OIDC e emissão/validação de JWT.
 */
public class AutenticarUsuarioService implements AutenticarUsuarioUseCase {

    private final IdentityProviderPort identityProvider;
    private final TokenProviderPort tokenProvider;

    public AutenticarUsuarioService(
            IdentityProviderPort identityProvider,
            TokenProviderPort tokenProvider
    ) {
        this.identityProvider = Objects.requireNonNull(identityProvider, "IdentityProviderPort é obrigatório");
        this.tokenProvider = Objects.requireNonNull(tokenProvider, "TokenProviderPort é obrigatório");
    }

    @Override
    public ResultadoAutenticacao autenticarLocal(AutenticacaoLocalCommand command) {
        if (command == null || isBlank(command.usuario()) || isBlank(command.senha())) {
            throw new AutenticacaoException("Usuário e senha são obrigatórios para login local.");
        }

        UsuarioAutenticado usuario = identityProvider.autenticarCredenciaisLocais(
                command.usuario().trim(),
                command.senha()
        );
        return emitirResultado(usuario);
    }

    @Override
    public ResultadoAutenticacao autenticarOAuth2(AutenticacaoOAuth2Command command) {
        if (command == null || (isBlank(command.authorizationCode()) && isBlank(command.idToken()))) {
            throw new AutenticacaoException(
                    "Informe o código de autorização (code) ou o idToken para o callback OAuth2/OIDC."
            );
        }

        UsuarioAutenticado usuario = identityProvider.autenticarOAuth2(
                normalizar(command.authorizationCode()),
                normalizar(command.redirectUri()),
                normalizar(command.idToken())
        );
        return emitirResultado(usuario);
    }

    @Override
    public UsuarioAutenticado validarToken(String token) {
        if (isBlank(token)) {
            throw new AutenticacaoException("Token JWT não informado.");
        }
        String tokenLimpo = token.startsWith("Bearer ") ? token.substring(7).trim() : token.trim();
        return tokenProvider.validarToken(tokenLimpo);
    }

    private ResultadoAutenticacao emitirResultado(UsuarioAutenticado usuario) {
        TokenProviderPort.TokenJwt tokenJwt = tokenProvider.gerarToken(usuario);
        return new ResultadoAutenticacao(
                tokenJwt.valor(),
                tokenJwt.tipo(),
                tokenJwt.expiresInSeconds(),
                tokenJwt.expiresAt(),
                usuario
        );
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String normalizar(String value) {
        return isBlank(value) ? null : value.trim();
    }
}
