package br.com.soc.sst.infrastructure.web.dto;

import br.com.soc.sst.application.port.in.RegistrarEntregaEpiUseCase.EntregaEpiResultado;
import br.com.soc.sst.domain.model.EntregaEpi;
import br.com.soc.sst.domain.model.StatusEntregaEpi;

import java.time.LocalDateTime;
import java.util.UUID;

public record EntregaEpiResponse(
        UUID id,
        String matriculaColaborador,
        UUID epiId,
        String codigoEpi,
        String caEpi,
        LocalDateTime dataEntrega,
        StatusEntregaEpi status
) {
    public static EntregaEpiResponse from(EntregaEpiResultado resultado) {
        EntregaEpi entrega = resultado.entrega();
        return new EntregaEpiResponse(
                entrega.getId(),
                entrega.getMatriculaColaborador(),
                entrega.getEpiId(),
                resultado.epi().getCodigo(),
                resultado.epi().getCa(),
                entrega.getDataEntrega(),
                entrega.getStatus()
        );
    }

    public static EntregaEpiResponse from(EntregaEpi entrega) {
        return new EntregaEpiResponse(
                entrega.getId(),
                entrega.getMatriculaColaborador(),
                entrega.getEpiId(),
                null,
                null,
                entrega.getDataEntrega(),
                entrega.getStatus()
        );
    }
}
