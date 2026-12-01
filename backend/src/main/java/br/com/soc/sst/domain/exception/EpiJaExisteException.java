package br.com.soc.sst.domain.exception;

/**
 * Exceção de domínio lançada ao tentar cadastrar um EPI com código já existente.
 */
public class EpiJaExisteException extends DomainException {

    private final String codigo;

    public EpiJaExisteException(String codigo) {
        super(String.format("Já existe um EPI cadastrado com o código '%s'.", codigo));
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}
