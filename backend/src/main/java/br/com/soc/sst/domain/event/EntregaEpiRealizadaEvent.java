package br.com.soc.sst.domain.event;

import br.com.soc.sst.domain.model.StatusEntregaEpi;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Evento de domínio / integração emitido após o registro bem-sucedido de uma entrega de EPI.
 */
public record EntregaEpiRealizadaEvent(
        UUID eventoId,
        UUID entregaId,
        String matriculaColaborador,
        String nomeColaborador,
        UUID epiId,
        String codigoEpi,
        String caEpi,
        LocalDateTime dataEntrega,
        StatusEntregaEpi status,
        Instant ocorridoEm
) {
    public EntregaEpiRealizadaEvent {
        Objects.requireNonNull(eventoId, "eventoId é obrigatório");
        Objects.requireNonNull(entregaId, "entregaId é obrigatório");
        Objects.requireNonNull(matriculaColaborador, "matriculaColaborador é obrigatório");
        Objects.requireNonNull(epiId, "epiId é obrigatório");
        Objects.requireNonNull(dataEntrega, "dataEntrega é obrigatório");
        Objects.requireNonNull(status, "status é obrigatório");
        Objects.requireNonNull(ocorridoEm, "ocorridoEm é obrigatório");
    }
}
