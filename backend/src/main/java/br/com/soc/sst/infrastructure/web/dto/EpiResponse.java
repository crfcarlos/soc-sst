package br.com.soc.sst.infrastructure.web.dto;

import br.com.soc.sst.domain.model.Epi;

import java.util.UUID;

public record EpiResponse(
        UUID id,
        String codigo,
        String descricao,
        String ca,
        boolean ativo
) {
    public static EpiResponse from(Epi epi) {
        return new EpiResponse(
                epi.getId(),
                epi.getCodigo(),
                epi.getDescricao(),
                epi.getCa(),
                epi.isAtivo()
        );
    }
}
