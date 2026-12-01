package br.com.soc.sst.infrastructure.adapter.out.security;

import br.com.soc.sst.application.port.out.TokenProviderPort.TokenJwt;
import br.com.soc.sst.domain.exception.AutenticacaoException;
import br.com.soc.sst.domain.model.MetodoAutenticacao;
import br.com.soc.sst.domain.model.UsuarioAutenticado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Adaptador de segurança - JwtTokenProviderAdapter (RS256)")
class JwtTokenProviderAdapterTest {

    private KeyPair keyPair;
    private JwtTokenProviderAdapter tokenProvider;

    @BeforeEach
    void setUp() throws Exception {
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
        keyGen.initialize(2048);
        keyPair = keyGen.generateKeyPair();

        Clock fixedClock = Clock.fixed(Instant.parse("2026-11-30T17:00:00Z"), ZoneOffset.UTC);
        tokenProvider = new JwtTokenProviderAdapter(
                "https://sst.soc.local/auth",
                3600L,
                keyPair.getPrivate(),
                keyPair.getPublic(),
                fixedClock
        );
    }

    @Test
    @DisplayName("Deve assinar e validar JWT RS256 preservando claims e roles")
    void deveAssinarEValidarJwtRs256() {
        UsuarioAutenticado usuario = new UsuarioAutenticado(
                "usr-01",
                "admin.sst",
                "admin.sst@soc.local",
                Set.of("SST_ADMIN", "SST_USER"),
                MetodoAutenticacao.LOCAL
        );

        TokenJwt token = tokenProvider.gerarToken(usuario);
        UsuarioAutenticado validado = tokenProvider.validarToken(token.valor());

        assertEquals("Bearer", token.tipo());
        assertEquals("usr-01", validado.id());
        assertEquals("admin.sst", validado.username());
        assertTrue(validado.roles().containsAll(Set.of("SST_ADMIN", "SST_USER")));
    }

    @Test
    @DisplayName("Deve rejeitar token JWT adulterado ou expirado")
    void deveRejeitarTokenAdulteradoOuExpirado() {
        UsuarioAutenticado usuario = new UsuarioAutenticado(
                "usr-02",
                "tecnico.sst",
                "tecnico.sst@soc.local",
                Set.of("SST_USER"),
                MetodoAutenticacao.OAUTH2_OIDC
        );

        TokenJwt token = tokenProvider.gerarToken(usuario);
        assertThrows(AutenticacaoException.class, () -> tokenProvider.validarToken(token.valor() + "x"));

        Clock clockExpirado = Clock.fixed(Instant.parse("2026-11-30T19:00:00Z"), ZoneOffset.UTC);
        JwtTokenProviderAdapter validadorNoFuturo = new JwtTokenProviderAdapter(
                "https://sst.soc.local/auth",
                3600L,
                keyPair.getPrivate(),
                keyPair.getPublic(),
                clockExpirado
        );
        assertThrows(AutenticacaoException.class, () -> validadorNoFuturo.validarToken(token.valor()));
    }
}
