package br.com.soc.sst.application.port.out;

import br.com.soc.sst.domain.model.Colaborador;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Porta de saída para persistência e recuperação de colaboradores.
 */
public interface ColaboradorRepositoryPort {

    Optional<Colaborador> buscarPorMatricula(String matricula);

    boolean existePorMatricula(String matricula);

    Optional<Colaborador> buscarPorId(UUID id);

    List<Colaborador> listarTodos();

    Colaborador salvar(Colaborador colaborador);
}
