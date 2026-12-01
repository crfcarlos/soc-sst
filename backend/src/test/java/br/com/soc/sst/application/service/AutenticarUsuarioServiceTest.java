package br.com.soc.sst.application.service;

import br.com.soc.sst.application.port.in.AutenticarUsuarioUseCase;
import br.com.soc.sst.application.port.in.AutenticarUsuarioUseCase.AutenticacaoLocalCommand;
import br.com.soc.sst.application.port.in.AutenticarUsuarioUseCase.AutenticacaoOAuth2Command;
import br.com.soc.sst.application.port.in.AutenticarUsuarioUseCase.ResultadoAutenticacao;
import br.com.soc.sst.application.port.out.IdentityProviderPort;
import br.com.soc.sst.application.port.out.TokenProviderPort;
import br.com.soc.sst.application.port.out.TokenProviderPort.TokenJwt;
import br.com.soc.sst.domain.exception.AutenticacaoException;
import br.com.soc.sst.domain.model.MetodoAutenticacao;
import br.com.soc.sst.domain.model.UsuarioAutenticado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Caso de uso - AutenticarUsuarioUseCase (Local e OAuth2/OIDC)")
class AutenticarUsuarioServiceTest {

    private static final Instant EXPIRES_AT = Instant.parse("2026-11-30T18:00:00Z");

    @Mock
    private IdentityProviderPort identityProvider;

    @Mock
    private TokenProviderPort tokenProvider;

    private AutenticarUsuarioUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new AutenticarUsuarioService(identityProvider, tokenProvider);
    }

    @Test
    @DisplayName("Deve autenticar login local válido e emitir token JWT")
    void deveAutenticarLoginLocalValidoEEmitirJwt() {
        UsuarioAutenticado usuario = new UsuarioAutenticado(
                "usr-admin-01",
                "admin.sst",
                "admin.sst@soc.local",
                Set.of("SST_ADMIN", "SST_USER"),
                MetodoAutenticacao.LOCAL
        );
        TokenJwt token = new TokenJwt("jwt.local.assinado", "Bearer", 3600L, EXPIRES_AT);

        when(identityProvider.autenticarCredenciaisLocais("admin.sst", "sst@2026")).thenReturn(usuario);
        when(tokenProvider.gerarToken(usuario)).thenReturn(token);

        ResultadoAutenticacao resultado = useCase.autenticarLocal(
                new AutenticacaoLocalCommand("  admin.sst  ", "sst@2026")
        );

        assertEquals("jwt.local.assinado", resultado.accessToken());
        assertEquals("Bearer", resultado.tokenType());
        assertEquals(3600L, resultado.expiresInSeconds());
        assertEquals(EXPIRES_AT, resultado.expiresAt());
        assertEquals(usuario, resultado.usuario());

        verify(identityProvider).autenticarCredenciaisLocais("admin.sst", "sst@2026");
        verify(tokenProvider).gerarToken(usuario);
        verifyNoMoreInteractions(identityProvider, tokenProvider);
    }

    @Test
    @DisplayName("Deve falhar login local quando usuário ou senha forem inválidos sem gerar token")
    void deveFalharLoginLocalQuandoCredenciaisInvalidas() {
        when(identityProvider.autenticarCredenciaisLocais("admin.sst", "senha-incorreta"))
                .thenThrow(new AutenticacaoException("Credenciais inválidas."));

        assertThrows(
                AutenticacaoException.class,
                () -> useCase.autenticarLocal(new AutenticacaoLocalCommand("admin.sst", "senha-incorreta"))
        );

        verify(identityProvider).autenticarCredenciaisLocais("admin.sst", "senha-incorreta");
        verify(tokenProvider, never()).gerarToken(any());
        verifyNoInteractions(tokenProvider);
    }

    @Test
    @DisplayName("Deve rejeitar comando de login local com usuário ou senha em branco sem acionar portas")
    void deveRejeitarLoginLocalComCamposEmBranco() {
        assertThrows(AutenticacaoException.class, () -> useCase.autenticarLocal(null));
        assertThrows(
                AutenticacaoException.class,
                () -> useCase.autenticarLocal(new AutenticacaoLocalCommand(" ", "sst@2026"))
        );
        assertThrows(
                AutenticacaoException.class,
                () -> useCase.autenticarLocal(new AutenticacaoLocalCommand("admin.sst", ""))
        );

        verifyNoInteractions(identityProvider, tokenProvider);
    }

    @Test
    @DisplayName("Deve autenticar fluxo OAuth2/OIDC válido via authorizationCode e emitir JWT")
    void deveAutenticarFluxoOAuth2Valido() {
        UsuarioAutenticado usuarioOidc = new UsuarioAutenticado(
                "oidc-tecnico-01",
                "tecnico.oidc",
                "tecnico.oidc@soc.local",
                Set.of("SST_USER"),
                MetodoAutenticacao.OAUTH2_OIDC
        );
        TokenJwt token = new TokenJwt("jwt.oauth2.assinado", "Bearer", 3600L, EXPIRES_AT);

        when(identityProvider.autenticarOAuth2("oauth2-code-tecnico", "https://app.soc.local/cb", null))
                .thenReturn(usuarioOidc);
        when(tokenProvider.gerarToken(usuarioOidc)).thenReturn(token);

        ResultadoAutenticacao resultado = useCase.autenticarOAuth2(
                new AutenticacaoOAuth2Command("oauth2-code-tecnico", "https://app.soc.local/cb", null)
        );

        assertEquals("jwt.oauth2.assinado", resultado.accessToken());
        assertEquals(MetodoAutenticacao.OAUTH2_OIDC, resultado.usuario().metodoAutenticacao());
        assertEquals("tecnico.oidc", resultado.usuario().username());

        verify(identityProvider).autenticarOAuth2("oauth2-code-tecnico", "https://app.soc.local/cb", null);
        verify(tokenProvider).gerarToken(usuarioOidc);
    }

    @Test
    @DisplayName("Deve falhar fluxo OAuth2 inválido quando provedor rejeitar código/idToken sem gerar JWT")
    void deveFalharFluxoOAuth2Invalido() {
        when(identityProvider.autenticarOAuth2("codigo-expirado", "https://app.soc.local/cb", null))
                .thenThrow(new AutenticacaoException("Código OAuth2 inválido."));

        assertThrows(
                AutenticacaoException.class,
                () -> useCase.autenticarOAuth2(
                        new AutenticacaoOAuth2Command("codigo-expirado", "https://app.soc.local/cb", null)
                )
        );

        verify(identityProvider).autenticarOAuth2("codigo-expirado", "https://app.soc.local/cb", null);
        verifyNoInteractions(tokenProvider);
    }

    @Test
    @DisplayName("Deve rejeitar callback OAuth2 sem authorizationCode nem idToken sem acionar portas")
    void deveRejeitarCallbackOAuth2SemParametros() {
        assertThrows(
                AutenticacaoException.class,
                () -> useCase.autenticarOAuth2(new AutenticacaoOAuth2Command(" ", "https://app.soc.local/cb", null))
        );

        verifyNoInteractions(identityProvider, tokenProvider);
    }

    @Test
    @DisplayName("Deve validar token JWT removendo prefixo Bearer e rejeitar token vazio")
    void deveValidarTokenJwt() {
        UsuarioAutenticado usuario = new UsuarioAutenticado(
                "usr-tecnico-01",
                "tecnico.sst",
                "tecnico.sst@soc.local",
                Set.of("SST_USER"),
                MetodoAutenticacao.LOCAL
        );
        when(tokenProvider.validarToken("abc.def.ghi")).thenReturn(usuario);

        UsuarioAutenticado validado = useCase.validarToken("Bearer abc.def.ghi");
        assertEquals(usuario, validado);
        verify(tokenProvider).validarToken("abc.def.ghi");

        assertThrows(AutenticacaoException.class, () -> useCase.validarToken("  "));
    }
}
