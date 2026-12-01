package br.com.soc.sst.application.service;

import br.com.soc.sst.application.port.in.ConsultarColaboradorUseCase.ColaboradorAptidao;
import br.com.soc.sst.application.port.in.GerenciarColaboradorUseCase;
import br.com.soc.sst.application.port.out.ColaboradorAptidaoCachePort;
import br.com.soc.sst.application.port.out.ColaboradorRepositoryPort;
import br.com.soc.sst.domain.exception.ColaboradorJaExisteException;
import br.com.soc.sst.domain.exception.ColaboradorNaoEncontradoException;
import br.com.soc.sst.domain.model.Colaborador;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Serviço de aplicação puro responsável pelo CRUD de colaboradores no MySQL
 * com exclusão lógica (inativação) e invalidação coerente do cache Redis.
 */
public class GerenciarColaboradorService implements GerenciarColaboradorUseCase {

    private final ColaboradorRepositoryPort colaboradorRepository;
    private final ColaboradorAptidaoCachePort aptidaoCache;
    private final Clock clock;

    public GerenciarColaboradorService(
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
    public List<ColaboradorAptidao> listarTodos(Boolean apenasAtivos) {
        LocalDate hoje = LocalDate.now(clock);
        return colaboradorRepository.listarTodos().stream()
                .filter(c -> apenasAtivos == null || c.isAtivo() == apenasAtivos)
                .map(c -> projetar(c, hoje))
                .toList();
    }

    @Override
    public ColaboradorAptidao criar(CriarColaboradorCommand command) {
        if (command == null) {
            throw new IllegalArgumentException("Os dados do colaborador são obrigatórios.");
        }
        String matricula = exigirMatriculaNormalizada(command.matricula());
        if (colaboradorRepository.existePorMatricula(matricula)) {
            throw new ColaboradorJaExisteException(matricula);
        }

        Colaborador novo = Colaborador.criar(
                command.nome(),
                matricula,
                command.cargo(),
                command.dataValidadeAso(),
                command.ativo()
        );
        Colaborador salvo = colaboradorRepository.salvar(novo);
        aptidaoCache.invalidar(salvo.getMatricula());

        return projetar(salvo, LocalDate.now(clock));
    }

    @Override
    public ColaboradorAptidao atualizar(AtualizarColaboradorCommand command) {
        if (command == null) {
            throw new IllegalArgumentException("Os dados para atualização do colaborador são obrigatórios.");
        }
        String matricula = exigirMatriculaNormalizada(command.matricula());
        Colaborador colaborador = colaboradorRepository.buscarPorMatricula(matricula)
                .orElseThrow(() -> new ColaboradorNaoEncontradoException(matricula));

        colaborador.atualizarDados(command.nome(), command.cargo());
        colaborador.renovarAso(command.dataValidadeAso());
        if (command.ativo()) {
            colaborador.ativar();
        } else {
            colaborador.inativar();
        }

        Colaborador atualizado = colaboradorRepository.salvar(colaborador);
        aptidaoCache.invalidar(atualizado.getMatricula());

        return projetar(atualizado, LocalDate.now(clock));
    }

    @Override
    public ColaboradorAptidao inativar(String matricula) {
        String matriculaNormalizada = exigirMatriculaNormalizada(matricula);
        Colaborador colaborador = colaboradorRepository.buscarPorMatricula(matriculaNormalizada)
                .orElseThrow(() -> new ColaboradorNaoEncontradoException(matriculaNormalizada));

        colaborador.inativar();
        Colaborador inativado = colaboradorRepository.salvar(colaborador);
        aptidaoCache.invalidar(inativado.getMatricula());

        return projetar(inativado, LocalDate.now(clock));
    }

    @Override
    public ColaboradorAptidao reativar(String matricula) {
        String matriculaNormalizada = exigirMatriculaNormalizada(matricula);
        Colaborador colaborador = colaboradorRepository.buscarPorMatricula(matriculaNormalizada)
                .orElseThrow(() -> new ColaboradorNaoEncontradoException(matriculaNormalizada));

        colaborador.ativar();
        Colaborador reativado = colaboradorRepository.salvar(colaborador);
        aptidaoCache.invalidar(reativado.getMatricula());

        return projetar(reativado, LocalDate.now(clock));
    }

    private static ColaboradorAptidao projetar(Colaborador colaborador, LocalDate hoje) {
        return new ColaboradorAptidao(
                colaborador,
                colaborador.statusAso(hoje),
                colaborador.estaApto(hoje),
                hoje
        );
    }

    private static String exigirMatriculaNormalizada(String matricula) {
        if (matricula == null || matricula.isBlank()) {
            throw new IllegalArgumentException("A matrícula do colaborador é obrigatória.");
        }
        return matricula.trim().toUpperCase(Locale.ROOT);
    }
}
