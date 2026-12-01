package br.com.soc.sst.domain.exception;

/**
 * Exceção de domínio lançada quando não há colaborador cadastrado para a matrícula informada.
 */
public class ColaboradorNaoEncontradoException extends DomainException {

    private final String matricula;

    public ColaboradorNaoEncontradoException(String matricula) {
        super(String.format("Colaborador não encontrado para a matrícula '%s'.", matricula));
        this.matricula = matricula;
    }

    public String getMatricula() {
        return matricula;
    }
}
