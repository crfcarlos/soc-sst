package br.com.soc.sst.domain.model;

import br.com.soc.sst.domain.exception.AsoVencidoException;
import br.com.soc.sst.domain.exception.ColaboradorInativoException;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Entidade de domínio pura (sem anotações de framework) representando um
 * colaborador acompanhado em Saúde e Segurança no Trabalho (SST).
 */
public class Colaborador {

    private final UUID id;
    private String nome;
    private final String matricula;
    private String cargo;
    private LocalDate dataValidadeAso;
    private boolean ativo;

    public Colaborador(
            UUID id,
            String nome,
            String matricula,
            String cargo,
            LocalDate dataValidadeAso,
            boolean ativo
    ) {
        this.id = Objects.requireNonNull(id, "O id do colaborador é obrigatório");
        this.nome = exigirTextoObrigatorio(nome, "O nome do colaborador é obrigatório");
        this.matricula = exigirTextoObrigatorio(matricula, "A matrícula do colaborador é obrigatória");
        this.cargo = exigirTextoObrigatorio(cargo, "O cargo do colaborador é obrigatório");
        this.dataValidadeAso = Objects.requireNonNull(dataValidadeAso, "A data de validade do ASO é obrigatória");
        this.ativo = ativo;
    }

    /**
     * Factory method para criação de novo colaborador com matrícula normalizada em caixa alta.
     */
    public static Colaborador criar(
            String nome,
            String matricula,
            String cargo,
            LocalDate dataValidadeAso,
            boolean ativo
    ) {
        String matriculaNormalizada = exigirTextoObrigatorio(matricula, "A matrícula do colaborador é obrigatória")
                .toUpperCase(Locale.ROOT);
        return new Colaborador(
                UUID.randomUUID(),
                nome,
                matriculaNormalizada,
                cargo,
                dataValidadeAso,
                ativo
        );
    }

    public UUID getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getMatricula() {
        return matricula;
    }

    public String getCargo() {
        return cargo;
    }

    public LocalDate getDataValidadeAso() {
        return dataValidadeAso;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public StatusAso statusAso() {
        return statusAso(LocalDate.now());
    }

    public StatusAso statusAso(LocalDate dataReferencia) {
        return StatusAso.avaliar(this.dataValidadeAso, dataReferencia);
    }

    public boolean estaApto() {
        return estaApto(LocalDate.now());
    }

    public boolean estaApto(LocalDate dataReferencia) {
        return this.ativo && statusAso(dataReferencia).isValido();
    }

    /**
     * Valida se o colaborador está apto para exercer atividades ocupacionais.
     *
     * @throws ColaboradorInativoException se o colaborador estiver inativo
     * @throws AsoVencidoException         se o ASO estiver vencido na data de referência
     */
    public void verificarAptidao(LocalDate dataReferencia) {
        if (!this.ativo) {
            throw new ColaboradorInativoException(this.matricula);
        }
        if (statusAso(dataReferencia).isVencido()) {
            throw new AsoVencidoException(this.matricula, this.dataValidadeAso);
        }
    }

    public void verificarAptidao() {
        verificarAptidao(LocalDate.now());
    }

    public void renovarAso(LocalDate novaDataValidade) {
        this.dataValidadeAso = Objects.requireNonNull(
                novaDataValidade,
                "A nova data de validade do ASO é obrigatória"
        );
    }

    public void atualizarDados(String nome, String cargo) {
        this.nome = exigirTextoObrigatorio(nome, "O nome do colaborador é obrigatório");
        this.cargo = exigirTextoObrigatorio(cargo, "O cargo do colaborador é obrigatório");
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
        if (!(o instanceof Colaborador that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
