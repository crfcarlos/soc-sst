package br.com.soc.sst.application.port.out;

import br.com.soc.sst.domain.model.Epi;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Porta de saída para persistência e consulta de EPIs.
 */
public interface EpiRepositoryPort {

    Optional<Epi> buscarPorId(UUID id);

    Optional<Epi> buscarPorCodigo(String codigo);

    boolean existePorCodigo(String codigo);

    List<Epi> listarTodos();

    Epi salvar(Epi epi);
}
