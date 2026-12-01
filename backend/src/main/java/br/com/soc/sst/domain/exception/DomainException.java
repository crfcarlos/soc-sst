package br.com.soc.sst.domain.exception;

/**
 * Exceção base para violações de regras de negócio do domínio SST.
 */
public abstract class DomainException extends RuntimeException {

    protected DomainException(String message) {
        super(message);
    }

    protected DomainException(String message, Throwable cause) {
        super(message, cause);
    }
}
