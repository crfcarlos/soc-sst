package br.com.soc.sst.application.port.out;

import br.com.soc.sst.domain.model.UsuarioAutenticado;

import java.time.Instant;

/**
 * Porta de saída para emissão e validação de tokens JWT.
 */
public interface TokenProviderPort {

    TokenJwt gerarToken(UsuarioAutenticado usuario);

    UsuarioAutenticado validarToken(String token);

    record TokenJwt(
            String valor,
            String tipo,
            long expiresInSeconds,
            Instant expiresAt
    ) {
    }
}
