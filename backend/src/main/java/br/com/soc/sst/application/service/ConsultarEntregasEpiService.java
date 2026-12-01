package br.com.soc.sst.application.service;

import br.com.soc.sst.application.port.in.ConsultarEntregasEpiUseCase;
import br.com.soc.sst.application.port.out.ColaboradorRepositoryPort;
import br.com.soc.sst.application.port.out.EntregaEpiRepositoryPort;
import br.com.soc.sst.domain.exception.ColaboradorNaoEncontradoException;
import br.com.soc.sst.domain.model.EntregaEpi;

import java.util.List;
import java.util.Objects;

/**
 * Serviço de aplicação puro para listagem de entregas de EPI por matrícula do colaborador.
 */
public class ConsultarEntregasEpiService implements ConsultarEntregasEpiUseCase {

    private final ColaboradorRepositoryPort colaboradorRepository;
    private final EntregaEpiRepositoryPort entregaEpiRepository;

    public ConsultarEntregasEpiService(
            ColaboradorRepositoryPort colaboradorRepository,
            EntregaEpiRepositoryPort entregaEpiRepository
    ) {
        this.colaboradorRepository = Objects.requireNonNull(
                colaboradorRepository,
                "ColaboradorRepositoryPort é obrigatório"
        );
        this.entregaEpiRepository = Objects.requireNonNull(
                entregaEpiRepository,
                "EntregaEpiRepositoryPort é obrigatório"
        );
    }

    @Override
    public List<EntregaEpi> listarPorMatricula(String matriculaColaborador) {
        if (matriculaColaborador == null || matriculaColaborador.isBlank()) {
            throw new IllegalArgumentException("A matrícula do colaborador é obrigatória.");
        }
        String matricula = matriculaColaborador.trim();
        colaboradorRepository.buscarPorMatricula(matricula)
                .orElseThrow(() -> new ColaboradorNaoEncontradoException(matricula));

        return entregaEpiRepository.buscarPorMatriculaColaborador(matricula);
    }
}
