package br.com.soc.sst.infrastructure.adapter.out.security;

import br.com.soc.sst.application.port.out.IdentityProviderPort;
import br.com.soc.sst.domain.exception.AutenticacaoException;
import br.com.soc.sst.domain.model.MetodoAutenticacao;
import br.com.soc.sst.domain.model.UsuarioAutenticado;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Adaptador de identidade em memória para testes imediatos no WildFly.
 * Suporta credenciais locais (com hash SHA-256 + salt) e simulação do fluxo
 * de callback OAuth2/OIDC (substituível futuramente por Keycloak / Entra ID / Auth0).
 */
@ApplicationScoped
public class InMemoryIdentityProviderAdapter implements IdentityProviderPort {

    private static final String DEMO_SALT = "soc-sst-dev-salt-v1";
    private static final String OAUTH2_DEMO_CODE_PREFIX = "oauth2-code-";

    private final Map<String, LocalUserRecord> usuariosLocais = new ConcurrentHashMap<>();
    private final Map<String, UsuarioAutenticado> codigosOAuth2 = new ConcurrentHashMap<>();

    @PostConstruct
    public void inicializarUsuariosDemo() {
        registrarUsuarioLocal(
                "usr-admin-01",
                "admin.sst",
                "admin.sst@soc.local",
                "sst@2026",
                Set.of("SST_ADMIN", "SST_USER")
        );

        registrarUsuarioLocal(
                "usr-tecnico-01",
                "tecnico.sst",
                "tecnico.sst@soc.local",
                "tecnico@2026",
                Set.of("SST_USER")
        );

        codigosOAuth2.put(
                "oauth2-code-admin",
                new UsuarioAutenticado(
                        "oidc-admin-01",
                        "admin.oidc",
                        "admin.oidc@soc.local",
                        Set.of("SST_ADMIN", "SST_USER"),
                        MetodoAutenticacao.OAUTH2_OIDC
                )
        );

        codigosOAuth2.put(
                "oauth2-code-tecnico",
                new UsuarioAutenticado(
                        "oidc-tecnico-01",
                        "tecnico.oidc",
                        "tecnico.oidc@soc.local",
                        Set.of("SST_USER"),
                        MetodoAutenticacao.OAUTH2_OIDC
                )
        );
    }

    @Override
    public UsuarioAutenticado autenticarCredenciaisLocais(String usuario, String senha) {
        LocalUserRecord registro = usuariosLocais.get(usuario.toLowerCase(Locale.ROOT));
        if (registro == null) {
            throw new AutenticacaoException("Credenciais inválidas.");
        }

        byte[] esperado = registro.senhaHash();
        byte[] fornecido = gerarHash(senha);
        if (!MessageDigest.isEqual(esperado, fornecido)) {
            throw new AutenticacaoException("Credenciais inválidas.");
        }

        return new UsuarioAutenticado(
                registro.id(),
                registro.username(),
                registro.email(),
                registro.roles(),
                MetodoAutenticacao.LOCAL
        );
    }

    @Override
    public UsuarioAutenticado autenticarOAuth2(String authorizationCode, String redirectUri, String idToken) {
        if (authorizationCode != null && !authorizationCode.isBlank()) {
            return trocarCodigoAutorizacao(authorizationCode);
        }
        if (idToken != null && !idToken.isBlank()) {
            return validarIdTokenExternoDemo(idToken);
        }
        throw new AutenticacaoException("Código de autorização ou idToken OAuth2/OIDC inválido.");
    }

    private UsuarioAutenticado trocarCodigoAutorizacao(String authorizationCode) {
        UsuarioAutenticado mapeado = codigosOAuth2.get(authorizationCode);
        if (mapeado != null) {
            return mapeado;
        }
        if (authorizationCode.startsWith(OAUTH2_DEMO_CODE_PREFIX)
                && authorizationCode.length() > OAUTH2_DEMO_CODE_PREFIX.length()) {
            String sufixo = authorizationCode.substring(OAUTH2_DEMO_CODE_PREFIX.length());
            return new UsuarioAutenticado(
                    "oidc-" + sufixo,
                    sufixo + ".oidc",
                    sufixo + ".oidc@soc.local",
                    Set.of("SST_USER"),
                    MetodoAutenticacao.OAUTH2_OIDC
            );
        }
        throw new AutenticacaoException(
                "Código de autorização OAuth2 inválido. Para testes locais utilize 'oauth2-code-admin' ou 'oauth2-code-tecnico'."
        );
    }

    /**
     * Validação simplificada de idToken em ambiente de demonstração (em produção deve
     * validar assinatura JWKS, issuer, audience e expiração contra o IdP corporativo).
     */
    private UsuarioAutenticado validarIdTokenExternoDemo(String idToken) {
        String[] partes = idToken.split("\\.");
        if (partes.length != 3) {
            throw new AutenticacaoException("Formato de idToken OIDC inválido.");
        }
        try {
            String payloadJson = new String(Base64.getUrlDecoder().decode(partes[1]), StandardCharsets.UTF_8);
            String sub = extrairCampoSimples(payloadJson, "sub");
            String email = extrairCampoSimples(payloadJson, "email");
            if (sub == null || sub.isBlank()) {
                throw new AutenticacaoException("Claim 'sub' ausente no idToken OIDC.");
            }
            return new UsuarioAutenticado(
                    sub,
                    sub,
                    email != null ? email : sub + "@oidc.local",
                    Set.of("SST_USER"),
                    MetodoAutenticacao.OAUTH2_OIDC
            );
        } catch (IllegalArgumentException e) {
            throw new AutenticacaoException("Não foi possível decodificar o idToken OIDC.", e);
        }
    }

    private void registrarUsuarioLocal(
            String id,
            String username,
            String email,
            String senhaPlain,
            Set<String> roles
    ) {
        usuariosLocais.put(
                username.toLowerCase(Locale.ROOT),
                new LocalUserRecord(id, username, email, gerarHash(senhaPlain), Set.copyOf(roles))
        );
    }

    private static byte[] gerarHash(String senha) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest((DEMO_SALT + ":" + senha).getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo SHA-256 indisponível na JVM.", e);
        }
    }

    private static String extrairCampoSimples(String json, String campo) {
        String chave = "\"" + campo + "\"";
        int idx = json.indexOf(chave);
        if (idx < 0) {
            return null;
        }
        int colon = json.indexOf(':', idx + chave.length());
        if (colon < 0) {
            return null;
        }
        int startQuote = json.indexOf('"', colon + 1);
        if (startQuote < 0) {
            return null;
        }
        int endQuote = json.indexOf('"', startQuote + 1);
        if (endQuote < 0) {
            return null;
        }
        return json.substring(startQuote + 1, endQuote);
    }

    private record LocalUserRecord(
            String id,
            String username,
            String email,
            byte[] senhaHash,
            Set<String> roles
    ) {
    }
}
