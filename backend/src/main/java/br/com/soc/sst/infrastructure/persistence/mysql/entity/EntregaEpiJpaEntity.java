package br.com.soc.sst.infrastructure.persistence.mysql.entity;

import br.com.soc.sst.domain.model.StatusEntregaEpi;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "entregas_epi",
        indexes = {
                @Index(name = "idx_entregas_epi_matricula", columnList = "matricula_colaborador"),
                @Index(name = "idx_entregas_epi_epi_id", columnList = "epi_id")
        }
)
public class EntregaEpiJpaEntity {

    @Id
    @Column(name = "id", length = 36, nullable = false, columnDefinition = "CHAR(36)")
    private String id;

    @Column(name = "matricula_colaborador", length = 50, nullable = false)
    private String matriculaColaborador;

    @Column(name = "epi_id", length = 36, nullable = false, columnDefinition = "CHAR(36)")
    private String epiId;

    @Column(name = "data_entrega", nullable = false)
    private LocalDateTime dataEntrega;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private StatusEntregaEpi status;

    protected EntregaEpiJpaEntity() {
    }

    public EntregaEpiJpaEntity(
            String id,
            String matriculaColaborador,
            String epiId,
            LocalDateTime dataEntrega,
            StatusEntregaEpi status
    ) {
        this.id = id;
        this.matriculaColaborador = matriculaColaborador;
        this.epiId = epiId;
        this.dataEntrega = dataEntrega;
        this.status = status;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getMatriculaColaborador() {
        return matriculaColaborador;
    }

    public void setMatriculaColaborador(String matriculaColaborador) {
        this.matriculaColaborador = matriculaColaborador;
    }

    public String getEpiId() {
        return epiId;
    }

    public void setEpiId(String epiId) {
        this.epiId = epiId;
    }

    public LocalDateTime getDataEntrega() {
        return dataEntrega;
    }

    public void setDataEntrega(LocalDateTime dataEntrega) {
        this.dataEntrega = dataEntrega;
    }

    public StatusEntregaEpi getStatus() {
        return status;
    }

    public void setStatus(StatusEntregaEpi status) {
        this.status = status;
    }
}
