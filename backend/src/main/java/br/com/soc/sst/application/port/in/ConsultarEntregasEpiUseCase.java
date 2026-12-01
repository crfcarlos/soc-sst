package br.com.soc.sst.application.port.in;

import br.com.soc.sst.domain.model.EntregaEpi;

import java.util.List;

/**
 * Porta de entrada (caso de uso) para consulta do histórico de entregas de EPI por colaborador.
 */
public interface ConsultarEntregasEpiUseCase {

    List<EntregaEpi> listarPorMatricula(String matriculaColaborador);
}
