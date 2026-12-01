package br.com.soc.sst.domain.exception;

/**
 * Exceção de domínio lançada quando se verifica aptidão de um colaborador inativo.
 */
public class ColaboradorInativoException extends DomainException {

    private final String matricula;

    public ColaboradorInativoException(String matricula) {
        super(String.format("Colaborador de matrícula '%s' encontra-se inativo.", matricula));
        this.matricula = matricula;
    }

    public String getMatricula() {
        return matricula;
    }
}
