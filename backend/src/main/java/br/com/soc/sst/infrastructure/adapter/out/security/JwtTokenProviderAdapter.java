package br.com.soc.sst.infrastructure.adapter.out.security;

import br.com.soc.sst.application.port.out.TokenProviderPort;
import br.com.soc.sst.domain.exception.AutenticacaoException;
import br.com.soc.sst.domain.model.MetodoAutenticacao;
import br.com.soc.sst.domain.model.UsuarioAutenticado;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Adaptador JWT RS256 compatível com MicroProfile JWT (SmallRye JWT no WildFly).
 * Emite tokens assinados com RSA-SHA256 contendo claims padrão MP-JWT (iss, sub, upn, groups, iat, exp, jti)
 * utilizando apenas APIs nativas do JDK, sem dependências externas extras no .war.
 */
@ApplicationScoped
public class JwtTokenProviderAdapter implements TokenProviderPort {

    private static final String HEADER_RS256_B64 = base64Url("{\"alg\":\"RS256\",\"typ\":\"JWT\"}");
    private static final Pattern STRING_CLAIM = Pattern.compile("\"([^\"]+)\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
    private static final Pattern NUMBER_CLAIM = Pattern.compile("\"([^\"]+)\"\\s*:\\s*(-?\\d+)");
    private static final Pattern GROUPS_CLAIM = Pattern.compile("\"groups\"\\s*:\\s*\\[(.*?)]");

    @Inject
    @ConfigProperty(name = "sst.jwt.issuer", defaultValue = "https://sst.soc.local/auth")
    String issuer;

    @Inject
    @ConfigProperty(name = "sst.jwt.expiration-seconds", defaultValue = "3600")
    long expirationSeconds;

    @Inject
    @ConfigProperty(name = "sst.jwt.private-key.location", defaultValue = "META-INF/privateKey.pem")
    String privateKeyLocation;

    @Inject
    @ConfigProperty(name = "sst.jwt.public-key.location", defaultValue = "META-INF/publicKey.pem")
    String publicKeyLocation;

    private Clock clock = Clock.systemUTC();
    private PrivateKey privateKey;
    private PublicKey publicKey;

    public JwtTokenProviderAdapter() {
    }

    /**
     * Construtor auxiliar para testes unitários sem container CDI.
     */
    public JwtTokenProviderAdapter(
            String issuer,
            long expirationSeconds,
            PrivateKey privateKey,
            PublicKey publicKey,
            Clock clock
    ) {
        this.issuer = issuer;
        this.expirationSeconds = expirationSeconds;
        this.privateKey = privateKey;
        this.publicKey = publicKey;
        this.clock = clock;
    }

    @PostConstruct
    void init() {
        if (this.privateKey == null) {
            this.privateKey = carregarChavePrivada(privateKeyLocation);
        }
        if (this.publicKey == null) {
            this.publicKey = carregarChavePublica(publicKeyLocation);
        }
    }

    @Override
    public TokenJwt gerarToken(UsuarioAutenticado usuario) {
        Instant agora = Instant.now(clock);
        Instant expiraEm = agora.plusSeconds(expirationSeconds);

        String payloadJson = montarPayloadJson(usuario, agora, expiraEm);
        String payloadB64 = base64Url(payloadJson);
        String conteudoAssinavel = HEADER_RS256_B64 + "." + payloadB64;
        String assinaturaB64 = assinarRs256(conteudoAssinavel);

        return new TokenJwt(
                conteudoAssinavel + "." + assinaturaB64,
                "Bearer",
                expirationSeconds,
                expiraEm
        );
    }

    @Override
    public UsuarioAutenticado validarToken(String token) {
        if (token == null || token.isBlank()) {
            throw new AutenticacaoException("Token JWT ausente.");
        }

        String[] partes = token.split("\\.");
        if (partes.length != 3) {
            throw new AutenticacaoException("Formato de token JWT inválido.");
        }

        String conteudoAssinado = partes[0] + "." + partes[1];
        verificarAssinaturaRs256(conteudoAssinado, partes[2]);

        String payloadJson = decodificarBase64Url(partes[1]);
        String tokenIssuer = extrairString(payloadJson, "iss");
        if (!issuer.equals(tokenIssuer)) {
            throw new AutenticacaoException("Issuer do token JWT inválido.");
        }

        Long exp = extrairLong(payloadJson, "exp");
        if (exp == null || Instant.ofEpochSecond(exp).isBefore(Instant.now(clock))) {
            throw new AutenticacaoException("Token JWT expirado.");
        }

        String sub = extrairString(payloadJson, "sub");
        String upn = extrairString(payloadJson, "upn");
        String email = extrairString(payloadJson, "email");
        String authMethod = extrairString(payloadJson, "auth_method");
        Set<String> groups = extrairGroups(payloadJson);

        if (sub == null || upn == null) {
            throw new AutenticacaoException("Claims obrigatórias ausentes no token JWT.");
        }

        MetodoAutenticacao metodo = parseMetodoAutenticacao(authMethod);
        return new UsuarioAutenticado(sub, upn, email, groups, metodo);
    }

    private String montarPayloadJson(UsuarioAutenticado usuario, Instant iat, Instant exp) {
        StringBuilder sb = new StringBuilder(256);
        sb.append('{');
        appendStringClaim(sb, "iss", issuer).append(',');
        appendStringClaim(sb, "sub", usuario.id()).append(',');
        appendStringClaim(sb, "upn", usuario.username()).append(',');
        appendStringClaim(sb, "email", usuario.email()).append(',');
        appendStringClaim(sb, "auth_method", usuario.metodoAutenticacao().name()).append(',');
        sb.append("\"groups\":[");
        List<String> rolesOrdenadas = new ArrayList<>(usuario.roles());
        rolesOrdenadas.sort(String::compareTo);
        for (int i = 0; i < rolesOrdenadas.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append('"').append(escapeJson(rolesOrdenadas.get(i))).append('"');
        }
        sb.append("],");
        sb.append("\"iat\":").append(iat.getEpochSecond()).append(',');
        sb.append("\"exp\":").append(exp.getEpochSecond()).append(',');
        appendStringClaim(sb, "jti", UUID.randomUUID().toString());
        sb.append('}');
        return sb.toString();
    }

    private String assinarRs256(String conteudo) {
        try {
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initSign(privateKey);
            signature.update(conteudo.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(signature.sign());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao assinar token JWT com RS256.", e);
        }
    }

    private void verificarAssinaturaRs256(String conteudo, String assinaturaB64) {
        try {
            byte[] assinatura = Base64.getUrlDecoder().decode(assinaturaB64);
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initVerify(publicKey);
            signature.update(conteudo.getBytes(StandardCharsets.UTF_8));
            if (!signature.verify(assinatura)) {
                throw new AutenticacaoException("Assinatura do token JWT inválida.");
            }
        } catch (IllegalArgumentException | GeneralSecurityException e) {
            throw new AutenticacaoException("Falha ao verificar assinatura do token JWT.", e);
        }
    }

    private static PrivateKey carregarChavePrivada(String resourcePath) {
        byte[] keyBytes = lerPemSemCabecalhos(resourcePath);
        try {
            PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(keyBytes);
            return KeyFactory.getInstance("RSA").generatePrivate(spec);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao carregar chave privada RSA em " + resourcePath, e);
        }
    }

    private static PublicKey carregarChavePublica(String resourcePath) {
        byte[] keyBytes = lerPemSemCabecalhos(resourcePath);
        try {
            X509EncodedKeySpec spec = new X509EncodedKeySpec(keyBytes);
            return KeyFactory.getInstance("RSA").generatePublic(spec);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao carregar chave pública RSA em " + resourcePath, e);
        }
    }

    private static byte[] lerPemSemCabecalhos(String resourcePath) {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        try (InputStream is = cl.getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new IllegalStateException("Arquivo PEM não encontrado no classpath: " + resourcePath);
            }
            String pem = new String(is.readAllBytes(), StandardCharsets.UTF_8)
                    .replaceAll("-----BEGIN [A-Z ]+-----", "")
                    .replaceAll("-----END [A-Z ]+-----", "")
                    .replaceAll("\\s+", "");
            return Base64.getDecoder().decode(pem);
        } catch (IOException e) {
            throw new IllegalStateException("Erro ao ler arquivo PEM: " + resourcePath, e);
        }
    }

    private static StringBuilder appendStringClaim(StringBuilder sb, String key, String value) {
        return sb.append('"').append(escapeJson(key)).append("\":\"").append(escapeJson(value)).append('"');
    }

    private static String escapeJson(String input) {
        if (input == null) {
            return "";
        }
        return input
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private static String base64Url(String raw) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    private static String decodificarBase64Url(String encoded) {
        try {
            return new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw new AutenticacaoException("Payload JWT inválido.", e);
        }
    }

    private static String extrairString(String json, String claim) {
        Matcher matcher = STRING_CLAIM.matcher(json);
        while (matcher.find()) {
            if (claim.equals(matcher.group(1))) {
                return matcher.group(2).replace("\\\"", "\"").replace("\\\\", "\\");
            }
        }
        return null;
    }

    private static Long extrairLong(String json, String claim) {
        Matcher matcher = NUMBER_CLAIM.matcher(json);
        while (matcher.find()) {
            if (claim.equals(matcher.group(1))) {
                return Long.parseLong(matcher.group(2));
            }
        }
        return null;
    }

    private static Set<String> extrairGroups(String json) {
        Set<String> groups = new LinkedHashSet<>();
        Matcher arrayMatcher = GROUPS_CLAIM.matcher(json);
        if (arrayMatcher.find()) {
            Matcher itemMatcher = Pattern.compile("\"((?:\\\\.|[^\"\\\\])*)\"").matcher(arrayMatcher.group(1));
            while (itemMatcher.find()) {
                groups.add(itemMatcher.group(1));
            }
        }
        return groups;
    }

    private static MetodoAutenticacao parseMetodoAutenticacao(String valor) {
        if (valor == null) {
            return MetodoAutenticacao.LOCAL;
        }
        try {
            return MetodoAutenticacao.valueOf(valor);
        } catch (IllegalArgumentException e) {
            return MetodoAutenticacao.LOCAL;
        }
    }
}
