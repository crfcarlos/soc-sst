package br.com.soc.sst.infrastructure.cache.redis;

import br.com.soc.sst.application.port.in.ConsultarColaboradorUseCase.ColaboradorAptidao;
import br.com.soc.sst.application.port.out.ColaboradorAptidaoCachePort;
import br.com.soc.sst.application.port.out.ColaboradorRepositoryPort;
import br.com.soc.sst.application.service.ConsultarColaboradorService;
import br.com.soc.sst.domain.model.Colaborador;
import br.com.soc.sst.domain.model.StatusAso;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RedisCacheSerializerAndFallbackTest {

    @Test
    void deveSerializarEDesserializarAptidaoCorretamente() {
        Colaborador colaborador = new Colaborador(
                UUID.fromString("11111111-1111-1111-1111-111111111101"),
                "Ana \"Paula\" Souza",
                "MAT-1001",
                "Técnica em SST",
                LocalDate.of(2027, 7, 30),
                true
        );
        ColaboradorAptidao original = new ColaboradorAptidao(
                colaborador,
                StatusAso.VALIDO,
                true,
                LocalDate.of(2026, 11, 30)
        );

        String json = ColaboradorAptidaoCacheSerializer.serialize(original);
        ColaboradorAptidao restaurado = ColaboradorAptidaoCacheSerializer.deserialize(json);

        assertEquals(original.colaborador().getId(), restaurado.colaborador().getId());
        assertEquals(original.colaborador().getNome(), restaurado.colaborador().getNome());
        assertEquals(original.statusAso(), restaurado.statusAso());
        assertEquals(original.apto(), restaurado.apto());
        assertEquals(original.dataReferencia(), restaurado.dataReferencia());
    }

    @Test
    void deveUsarCacheNaSegundaConsultaReduzindoIdasAoRepositorio() {
        Clock clock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);
        AtomicInteger consultasBanco = new AtomicInteger(0);
        Colaborador colaborador = new Colaborador(
                UUID.randomUUID(), "Ana Paula", "MAT-1001", "Técnica SST", LocalDate.of(2027, 5, 1), true
        );

        ColaboradorRepositoryPort repo = new ColaboradorRepositoryPort() {
            @Override
            public Optional<Colaborador> buscarPorMatricula(String matricula) {
                consultasBanco.incrementAndGet();
                return Optional.of(colaborador);
            }

            @Override
            public boolean existePorMatricula(String matricula) {
                return true;
            }

            @Override
            public Optional<Colaborador> buscarPorId(UUID id) {
                return Optional.of(colaborador);
            }

            @Override
            public List<Colaborador> listarTodos() {
                return List.of(colaborador);
            }

            @Override
            public Colaborador salvar(Colaborador c) {
                return c;
            }
        };

        Map<String, ColaboradorAptidao> cacheEmMemoria = new HashMap<>();
        ColaboradorAptidaoCachePort cachePort = new ColaboradorAptidaoCachePort() {
            @Override
            public Optional<ColaboradorAptidao> buscarPorMatricula(String matricula) {
                return Optional.ofNullable(cacheEmMemoria.get(matricula));
            }

            @Override
            public void armazenar(String matricula, ColaboradorAptidao aptidao) {
                cacheEmMemoria.put(matricula, aptidao);
            }

            @Override
            public void invalidar(String matricula) {
                cacheEmMemoria.remove(matricula);
            }
        };

        ConsultarColaboradorService service = new ConsultarColaboradorService(repo, cachePort, clock);

        service.consultarPorMatricula("MAT-1001");
        service.consultarPorMatricula("MAT-1001");
        assertEquals(1, consultasBanco.get());

        service.invalidarCache("MAT-1001");
        service.consultarPorMatricula("MAT-1001");
        assertEquals(2, consultasBanco.get());
    }

    @Test
    void deveOperarComSegurancaQuandoRedisEstiverDesabilitado() {
        RedisColaboradorAptidaoCacheAdapter adapter = new RedisColaboradorAptidaoCacheAdapter(false, null, 120);
        assertTrue(adapter.buscarPorMatricula("MAT-1001").isEmpty());
        adapter.invalidar("MAT-1001");
    }
}
