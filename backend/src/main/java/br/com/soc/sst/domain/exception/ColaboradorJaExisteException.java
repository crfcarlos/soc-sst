package br.com.soc.sst.domain.exception;

/**
 * Exceção de domínio lançada ao tentar cadastrar um colaborador com matrícula já existente.
 */
public class ColaboradorJaExisteException extends DomainException {

    private final String matricula;

    public ColaboradorJaExisteException(String matricula) {
        super(String.format("Já existe um colaborador cadastrado com a matrícula '%s'.", matricula));
        this.matricula = matricula;
    }

    public String getMatricula() {
        return matricula;
    }
}
