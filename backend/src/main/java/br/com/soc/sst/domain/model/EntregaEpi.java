package br.com.soc.sst.domain.model;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Entidade de domínio pura que representa o registro de entrega de um EPI
 * a um colaborador apto.
 */
public class EntregaEpi {

    private final UUID id;
    private final String matriculaColaborador;
    private final UUID epiId;
    private final LocalDateTime dataEntrega;
    private StatusEntregaEpi status;

    public EntregaEpi(
            UUID id,
            String matriculaColaborador,
            UUID epiId,
            LocalDateTime dataEntrega,
            StatusEntregaEpi status
    ) {
        this.id = Objects.requireNonNull(id, "O id da entrega de EPI é obrigatório");
        if (matriculaColaborador == null || matriculaColaborador.isBlank()) {
            throw new IllegalArgumentException("A matrícula do colaborador é obrigatória");
        }
        this.matriculaColaborador = matriculaColaborador.trim();
        this.epiId = Objects.requireNonNull(epiId, "O id do EPI é obrigatório");
        this.dataEntrega = Objects.requireNonNull(dataEntrega, "A data de entrega do EPI é obrigatória");
        this.status = Objects.requireNonNull(status, "O status da entrega de EPI é obrigatório");
    }

    public static EntregaEpi registrar(
            String matriculaColaborador,
            UUID epiId,
            LocalDateTime dataEntrega
    ) {
        return new EntregaEpi(
                UUID.randomUUID(),
                matriculaColaborador,
                epiId,
                dataEntrega,
                StatusEntregaEpi.ENTREGUE
        );
    }

    public UUID getId() {
        return id;
    }

    public String getMatriculaColaborador() {
        return matriculaColaborador;
    }

    public UUID getEpiId() {
        return epiId;
    }

    public LocalDateTime getDataEntrega() {
        return dataEntrega;
    }

    public StatusEntregaEpi getStatus() {
        return status;
    }

    public void marcarDevolvido() {
        this.status = StatusEntregaEpi.DEVOLVIDO;
    }

    public void cancelar() {
        this.status = StatusEntregaEpi.CANCELADO;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof EntregaEpi that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
