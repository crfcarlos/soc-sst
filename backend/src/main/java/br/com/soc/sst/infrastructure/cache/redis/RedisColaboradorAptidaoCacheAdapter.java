package br.com.soc.sst.infrastructure.cache.redis;

import br.com.soc.sst.application.port.in.ConsultarColaboradorUseCase.ColaboradorAptidao;
import br.com.soc.sst.application.port.out.ColaboradorAptidaoCachePort;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;
import redis.clients.jedis.exceptions.JedisException;

import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Adaptador de cache Redis (Jedis) para consultas de aptidão/status do ASO
 * por matrícula, com TTL curto e degradação graciosa em caso de indisponibilidade.
 */
@ApplicationScoped
public class RedisColaboradorAptidaoCacheAdapter implements ColaboradorAptidaoCachePort {

    private static final Logger LOGGER = Logger.getLogger(RedisColaboradorAptidaoCacheAdapter.class.getName());
    private static final String KEY_PREFIX = "sst:colaborador:aptidao:";

    @Inject
    @ConfigProperty(name = "sst.redis.enabled", defaultValue = "true")
    boolean enabled;

    @Inject
    @ConfigProperty(name = "sst.redis.host", defaultValue = "localhost")
    String host;

    @Inject
    @ConfigProperty(name = "sst.redis.port", defaultValue = "6379")
    int port;

    @Inject
    @ConfigProperty(name = "sst.redis.password")
    Optional<String> password = Optional.empty();

    @Inject
    @ConfigProperty(name = "sst.redis.ttl-seconds", defaultValue = "120")
    long ttlSeconds;

    @Inject
    @ConfigProperty(name = "sst.redis.timeout-ms", defaultValue = "1000")
    int timeoutMs;

    private JedisPool jedisPool;

    public RedisColaboradorAptidaoCacheAdapter() {
    }

    /**
     * Construtor auxiliar para testes unitários sem container CDI.
     */
    public RedisColaboradorAptidaoCacheAdapter(boolean enabled, JedisPool jedisPool, long ttlSeconds) {
        this.enabled = enabled;
        this.jedisPool = jedisPool;
        this.ttlSeconds = ttlSeconds;
    }

    @PostConstruct
    void init() {
        if (!enabled) {
            LOGGER.info("Cache Redis desabilitado por configuração (sst.redis.enabled=false).");
            return;
        }
        try {
            JedisPoolConfig poolConfig = new JedisPoolConfig();
            poolConfig.setMaxTotal(16);
            poolConfig.setMaxIdle(8);
            poolConfig.setMinIdle(1);
            poolConfig.setMaxWait(Duration.ofMillis(timeoutMs));

            String senhaEfetiva = password
                    .filter(p -> !p.isBlank())
                    .orElse(null);
            this.jedisPool = new JedisPool(poolConfig, host, port, timeoutMs, senhaEfetiva);
            LOGGER.info(() -> String.format(
                    "Pool Redis inicializado para %s:%d (TTL=%ds).",
                    host,
                    port,
                    ttlSeconds
            ));
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Falha ao inicializar pool Redis; operando sem cache.", e);
            this.jedisPool = null;
        }
    }

    @PreDestroy
    void shutdown() {
        if (jedisPool != null && !jedisPool.isClosed()) {
            jedisPool.close();
        }
    }

    @Override
    public Optional<ColaboradorAptidao> buscarPorMatricula(String matricula) {
        if (!estaAtivo() || matricula == null || matricula.isBlank()) {
            return Optional.empty();
        }
        String key = buildKey(matricula);
        try (Jedis jedis = jedisPool.getResource()) {
            String raw = jedis.get(key);
            if (raw == null || raw.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(ColaboradorAptidaoCacheSerializer.deserialize(raw));
        } catch (JedisException | IllegalArgumentException e) {
            LOGGER.log(Level.WARNING, "Falha ao consultar cache Redis para chave " + key + "; seguindo para o MySQL.", e);
            return Optional.empty();
        }
    }

    @Override
    public void armazenar(String matricula, ColaboradorAptidao aptidao) {
        if (!estaAtivo() || matricula == null || matricula.isBlank() || aptidao == null) {
            return;
        }
        String key = buildKey(matricula);
        try (Jedis jedis = jedisPool.getResource()) {
            String payload = ColaboradorAptidaoCacheSerializer.serialize(aptidao);
            jedis.setex(key, Math.max(1L, ttlSeconds), payload);
        } catch (JedisException e) {
            LOGGER.log(Level.WARNING, "Falha ao gravar no cache Redis para chave " + key + ".", e);
        }
    }

    @Override
    public void invalidar(String matricula) {
        if (!estaAtivo() || matricula == null || matricula.isBlank()) {
            return;
        }
        String key = buildKey(matricula);
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.del(key);
        } catch (JedisException e) {
            LOGGER.log(Level.WARNING, "Falha ao invalidar cache Redis para chave " + key + ".", e);
        }
    }

    private boolean estaAtivo() {
        return enabled && jedisPool != null && !jedisPool.isClosed();
    }

    static String buildKey(String matricula) {
        return KEY_PREFIX + matricula.trim().toUpperCase(Locale.ROOT);
    }
}
