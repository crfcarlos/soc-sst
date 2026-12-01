package br.com.soc.sst.application.port.out;

import br.com.soc.sst.domain.model.EntregaEpi;

import java.util.List;

/**
 * Porta de saída para persistência e consulta de entregas de EPI.
 */
public interface EntregaEpiRepositoryPort {

    EntregaEpi salvar(EntregaEpi entregaEpi);

    List<EntregaEpi> buscarPorMatriculaColaborador(String matriculaColaborador);
}
