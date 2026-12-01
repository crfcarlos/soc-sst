package br.com.soc.sst.domain.model;

import br.com.soc.sst.domain.exception.EpiInativoException;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Entidade de domínio pura (sem anotações de framework) que representa um
 * Equipamento de Proteção Individual (EPI) e seu Certificado de Aprovação (CA).
 */
public class Epi {

    private final UUID id;
    private final String codigo;
    private String descricao;
    private String ca;
    private boolean ativo;

    public Epi(UUID id, String codigo, String descricao, String ca, boolean ativo) {
        this.id = Objects.requireNonNull(id, "O id do EPI é obrigatório");
        this.codigo = exigirTextoObrigatorio(codigo, "O código do EPI é obrigatório");
        this.descricao = exigirTextoObrigatorio(descricao, "A descrição do EPI é obrigatória");
        this.ca = exigirTextoObrigatorio(ca, "O Certificado de Aprovação (CA) do EPI é obrigatório");
        this.ativo = ativo;
    }

    /**
     * Factory method para criação de novo EPI com código e CA normalizados em caixa alta.
     */
    public static Epi criar(String codigo, String descricao, String ca, boolean ativo) {
        String codigoNormalizado = exigirTextoObrigatorio(codigo, "O código do EPI é obrigatório")
                .toUpperCase(Locale.ROOT);
        String caNormalizado = exigirTextoObrigatorio(ca, "O Certificado de Aprovação (CA) do EPI é obrigatório")
                .toUpperCase(Locale.ROOT);
        return new Epi(UUID.randomUUID(), codigoNormalizado, descricao, caNormalizado, ativo);
    }

    public UUID getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getCa() {
        return ca;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void verificarDisponibilidade() {
        if (!this.ativo) {
            throw new EpiInativoException(this.id, this.codigo);
        }
    }

    public void atualizar(String descricao, String ca) {
        this.descricao = exigirTextoObrigatorio(descricao, "A descrição do EPI é obrigatória");
        this.ca = exigirTextoObrigatorio(ca, "O Certificado de Aprovação (CA) do EPI é obrigatório");
    }

    public void ativar() {
        this.ativo = true;
    }

    public void inativar() {
        this.ativo = false;
    }

    private static String exigirTextoObrigatorio(String valor, String mensagem) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensagem);
        }
        return valor.trim();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Epi that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
