package br.com.soc.sst.infrastructure.web.dto;

import br.com.soc.sst.application.port.in.AutenticarUsuarioUseCase;

import java.time.Instant;
import java.util.Set;

public record AuthTokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        Instant expiresAt,
        String subject,
        String email,
        Set<String> roles,
        String metodoAutenticacao
) {
    public static AuthTokenResponse from(AutenticarUsuarioUseCase.ResultadoAutenticacao resultado) {
        return new AuthTokenResponse(
                resultado.accessToken(),
                resultado.tokenType(),
                resultado.expiresInSeconds(),
                resultado.expiresAt(),
                resultado.usuario().username(),
                resultado.usuario().email(),
                resultado.usuario().roles(),
                resultado.usuario().metodoAutenticacao().name()
        );
    }
}
