package br.com.soc.sst.application.port.in;

import br.com.soc.sst.domain.model.Epi;

import java.util.List;
import java.util.UUID;

/**
 * Porta de entrada (caso de uso) para gerenciamento CRUD de EPIs
 * com inativação lógica e reativação controladas para rastreabilidade NR-6.
 */
public interface GerenciarEpiUseCase {

    List<Epi> listarTodos(Boolean apenasAtivos);

    Epi buscarPorId(UUID id);

    Epi criar(CriarEpiCommand command);

    Epi atualizar(AtualizarEpiCommand command);

    Epi inativar(UUID id);

    Epi reativar(UUID id);

    record CriarEpiCommand(String codigo, String descricao, String ca, boolean ativo) {
    }

    record AtualizarEpiCommand(UUID id, String descricao, String ca) {
    }
}
