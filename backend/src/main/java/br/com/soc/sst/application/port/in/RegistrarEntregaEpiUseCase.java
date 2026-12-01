package br.com.soc.sst.application.port.in;

import br.com.soc.sst.domain.model.EntregaEpi;
import br.com.soc.sst.domain.model.Epi;

import java.util.UUID;

/**
 * Porta de entrada (caso de uso) para registrar a entrega de um EPI
 * após validação da aptidão/status do ASO do colaborador.
 */
public interface RegistrarEntregaEpiUseCase {

    EntregaEpiResultado registrar(RegistrarEntregaEpiCommand command);

    record RegistrarEntregaEpiCommand(String matriculaColaborador, UUID epiId) {
    }

    record EntregaEpiResultado(
            EntregaEpi entrega,
            Epi epi,
            String nomeColaborador
    ) {
    }
}
