package br.com.soc.sst.infrastructure.persistence.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(
        name = "colaboradores",
        indexes = {
                @Index(name = "idx_colaboradores_matricula", columnList = "matricula", unique = true)
        }
)
public class ColaboradorJpaEntity {

    @Id
    @Column(name = "id", length = 36, nullable = false, columnDefinition = "CHAR(36)")
    private String id;

    @Column(name = "nome", length = 150, nullable = false)
    private String nome;

    @Column(name = "matricula", length = 50, nullable = false, unique = true)
    private String matricula;

    @Column(name = "cargo", length = 120, nullable = false)
    private String cargo;

    @Column(name = "data_validade_aso", nullable = false)
    private LocalDate dataValidadeAso;

    @Column(name = "ativo", nullable = false)
    private boolean ativo;

    protected ColaboradorJpaEntity() {
    }

    public ColaboradorJpaEntity(
            String id,
            String nome,
            String matricula,
            String cargo,
            LocalDate dataValidadeAso,
            boolean ativo
    ) {
        this.id = id;
        this.nome = nome;
        this.matricula = matricula;
        this.cargo = cargo;
        this.dataValidadeAso = dataValidadeAso;
        this.ativo = ativo;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getMatricula() {
        return matricula;
    }

    public void setMatricula(String matricula) {
        this.matricula = matricula;
    }

    public String getCargo() {
        return cargo;
    }

    public void setCargo(String cargo) {
        this.cargo = cargo;
    }

    public LocalDate getDataValidadeAso() {
        return dataValidadeAso;
    }

    public void setDataValidadeAso(LocalDate dataValidadeAso) {
        this.dataValidadeAso = dataValidadeAso;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }
}
