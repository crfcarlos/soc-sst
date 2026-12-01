package br.com.soc.sst.application.service;

import br.com.soc.sst.application.port.in.GerenciarEpiUseCase;
import br.com.soc.sst.application.port.out.EpiRepositoryPort;
import br.com.soc.sst.domain.exception.EpiJaExisteException;
import br.com.soc.sst.domain.exception.EpiNaoEncontradoException;
import br.com.soc.sst.domain.model.Epi;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Serviço de aplicação puro responsável pelo CRUD de EPIs persistidos no MySQL,
 * garantindo unicidade de código e inativação/reativação lógica para auditoria NR-6.
 */
public class GerenciarEpiService implements GerenciarEpiUseCase {

    private final EpiRepositoryPort epiRepository;

    public GerenciarEpiService(EpiRepositoryPort epiRepository) {
        this.epiRepository = Objects.requireNonNull(epiRepository, "EpiRepositoryPort é obrigatório");
    }

    @Override
    public List<Epi> listarTodos(Boolean apenasAtivos) {
        return epiRepository.listarTodos().stream()
                .filter(epi -> apenasAtivos == null || epi.isAtivo() == apenasAtivos)
                .toList();
    }

    @Override
    public Epi buscarPorId(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("O identificador do EPI é obrigatório.");
        }
        return epiRepository.buscarPorId(id)
                .orElseThrow(() -> new EpiNaoEncontradoException(id));
    }

    @Override
    public Epi criar(CriarEpiCommand command) {
        if (command == null) {
            throw new IllegalArgumentException("Os dados do EPI são obrigatórios.");
        }
        if (command.codigo() == null || command.codigo().isBlank()) {
            throw new IllegalArgumentException("O código do EPI é obrigatório.");
        }
        String codigoNormalizado = command.codigo().trim().toUpperCase(Locale.ROOT);
        if (epiRepository.existePorCodigo(codigoNormalizado)) {
            throw new EpiJaExisteException(codigoNormalizado);
        }

        Epi novo = Epi.criar(codigoNormalizado, command.descricao(), command.ca(), command.ativo());
        return epiRepository.salvar(novo);
    }

    @Override
    public Epi atualizar(AtualizarEpiCommand command) {
        if (command == null || command.id() == null) {
            throw new IllegalArgumentException("O identificador e os dados do EPI são obrigatórios.");
        }
        Epi existente = buscarPorId(command.id());
        String caNormalizado = command.ca() == null ? null : command.ca().trim().toUpperCase(Locale.ROOT);
        existente.atualizar(command.descricao(), caNormalizado);
        return epiRepository.salvar(existente);
    }

    @Override
    public Epi inativar(UUID id) {
        Epi existente = buscarPorId(id);
        existente.inativar();
        return epiRepository.salvar(existente);
    }

    @Override
    public Epi reativar(UUID id) {
        Epi existente = buscarPorId(id);
        existente.ativar();
        return epiRepository.salvar(existente);
    }
}
