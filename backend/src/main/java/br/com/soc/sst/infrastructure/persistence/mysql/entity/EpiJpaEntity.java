package br.com.soc.sst.infrastructure.persistence.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(
        name = "epis",
        indexes = {
                @Index(name = "idx_epis_codigo", columnList = "codigo", unique = true)
        }
)
public class EpiJpaEntity {

    @Id
    @Column(name = "id", length = 36, nullable = false, columnDefinition = "CHAR(36)")
    private String id;

    @Column(name = "codigo", length = 50, nullable = false, unique = true)
    private String codigo;

    @Column(name = "descricao", length = 200, nullable = false)
    private String descricao;

    @Column(name = "ca", length = 30, nullable = false)
    private String ca;

    @Column(name = "ativo", nullable = false)
    private boolean ativo;

    protected EpiJpaEntity() {
    }

    public EpiJpaEntity(String id, String codigo, String descricao, String ca, boolean ativo) {
        this.id = id;
        this.codigo = codigo;
        this.descricao = descricao;
        this.ca = ca;
        this.ativo = ativo;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public String getCa() {
        return ca;
    }

    public void setCa(String ca) {
        this.ca = ca;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }
}
