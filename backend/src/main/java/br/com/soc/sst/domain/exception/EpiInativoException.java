package br.com.soc.sst.domain.exception;

import java.util.UUID;

public class EpiInativoException extends DomainException {

    private final UUID epiId;
    private final String codigo;

    public EpiInativoException(UUID epiId, String codigo) {
        super(String.format("EPI '%s' (id=%s) encontra-se inativo e não pode ser entregue.", codigo, epiId));
        this.epiId = epiId;
        this.codigo = codigo;
    }

    public UUID getEpiId() {
        return epiId;
    }

    public String getCodigo() {
        return codigo;
    }
}
