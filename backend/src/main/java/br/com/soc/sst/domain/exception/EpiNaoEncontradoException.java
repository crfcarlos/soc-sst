package br.com.soc.sst.domain.exception;

import java.util.UUID;

public class EpiNaoEncontradoException extends DomainException {

    private final UUID epiId;

    public EpiNaoEncontradoException(UUID epiId) {
        super(String.format("EPI não encontrado para o identificador '%s'.", epiId));
        this.epiId = epiId;
    }

    public UUID getEpiId() {
        return epiId;
    }
}
