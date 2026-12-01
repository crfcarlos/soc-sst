package br.com.soc.sst.domain.model;

import java.util.Objects;
import java.util.Set;

/**
 * Representa a identidade autenticada no domínio SST.
 */
public record UsuarioAutenticado(
        String id,
        String username,
        String email,
        Set<String> roles,
        MetodoAutenticacao metodoAutenticacao
) {
    public UsuarioAutenticado {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("O id do usuário é obrigatório");
        }
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("O username do usuário é obrigatório");
        }
        email = (email == null || email.isBlank()) ? username : email.trim();
        roles = roles == null ? Set.of() : Set.copyOf(roles);
        Objects.requireNonNull(metodoAutenticacao, "O método de autenticação é obrigatório");
    }
}
