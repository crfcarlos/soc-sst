package br.com.soc.sst.application.service;

import br.com.soc.sst.application.port.in.ConsultarColaboradorUseCase;
import br.com.soc.sst.application.port.out.ColaboradorAptidaoCachePort;
import br.com.soc.sst.application.port.out.ColaboradorRepositoryPort;
import br.com.soc.sst.domain.exception.ColaboradorNaoEncontradoException;
import br.com.soc.sst.domain.model.Colaborador;
import br.com.soc.sst.domain.model.StatusAso;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Serviço de aplicação puro para consulta de colaborador e validação de aptidão
 * ocupacional pelo status do ASO, aplicando estratégia cache-aside para reduzir
 * consultas repetitivas ao banco relacional.
 */
public class ConsultarColaboradorService implements ConsultarColaboradorUseCase {

    private final ColaboradorRepositoryPort colaboradorRepository;
    private final ColaboradorAptidaoCachePort aptidaoCache;
    private final Clock clock;

    public ConsultarColaboradorService(ColaboradorRepositoryPort colaboradorRepository, Clock clock) {
        this(colaboradorRepository, ColaboradorAptidaoCachePort.noOp(), clock);
    }

    public ConsultarColaboradorService(
            ColaboradorRepositoryPort colaboradorRepository,
            ColaboradorAptidaoCachePort aptidaoCache,
            Clock clock
    ) {
        this.colaboradorRepository = Objects.requireNonNull(
                colaboradorRepository,
                "ColaboradorRepositoryPort é obrigatório"
        );
        this.aptidaoCache = Objects.requireNonNull(aptidaoCache, "ColaboradorAptidaoCachePort é obrigatório");
        this.clock = Objects.requireNonNull(clock, "Clock é obrigatório");
    }

    @Override
    public ColaboradorAptidao consultarPorMatricula(String matricula) {
        String matriculaNormalizada = exigirMatricula(matricula);
        LocalDate hoje = LocalDate.now(clock);

        Optional<ColaboradorAptidao> emCache = aptidaoCache.buscarPorMatricula(matriculaNormalizada)
                .filter(item -> hoje.equals(item.dataReferencia()));
        if (emCache.isPresent()) {
            return emCache.get();
        }

        Colaborador colaborador = colaboradorRepository.buscarPorMatricula(matriculaNormalizada)
                .orElseThrow(() -> new ColaboradorNaoEncontradoException(matriculaNormalizada));

        StatusAso statusAso = colaborador.statusAso(hoje);
        boolean apto = colaborador.estaApto(hoje);
        ColaboradorAptidao resultado = new ColaboradorAptidao(colaborador, statusAso, apto, hoje);

        aptidaoCache.armazenar(matriculaNormalizada, resultado);
        return resultado;
    }

    @Override
    public ColaboradorAptidao consultarVerificandoAptidao(String matricula) {
        ColaboradorAptidao resultado = consultarPorMatricula(matricula);
        LocalDate hoje = LocalDate.now(clock);

        resultado.colaborador().verificarAptidao(hoje);

        return resultado;
    }

    public void invalidarCache(String matricula) {
        if (matricula != null && !matricula.isBlank()) {
            aptidaoCache.invalidar(matricula.trim());
        }
    }

    private static String exigirMatricula(String matricula) {
        if (matricula == null || matricula.isBlank()) {
            throw new IllegalArgumentException("A matrícula do colaborador é obrigatória.");
        }
        return matricula.trim();
    }
}
