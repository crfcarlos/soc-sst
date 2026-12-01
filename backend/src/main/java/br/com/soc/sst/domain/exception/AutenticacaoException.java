package br.com.soc.sst.domain.exception;

/**
 * Exceção de domínio para falhas de autenticação local, OAuth2/OIDC ou validação de JWT.
 */
public class AutenticacaoException extends DomainException {

    public AutenticacaoException(String message) {
        super(message);
    }

    public AutenticacaoException(String message, Throwable cause) {
        super(message, cause);
    }
}
