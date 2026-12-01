package br.com.soc.sst.infrastructure.web.dto;

import br.com.soc.sst.application.port.in.ConsultarColaboradorUseCase;
import br.com.soc.sst.domain.model.Colaborador;
import br.com.soc.sst.domain.model.StatusAso;

import java.time.LocalDate;
import java.util.UUID;

public record ColaboradorResponse(
        UUID id,
        String nome,
        String matricula,
        String cargo,
        LocalDate dataValidadeAso,
        boolean ativo,
        StatusAso statusAso,
        boolean apto,
        LocalDate dataReferencia
) {
    public static ColaboradorResponse from(ConsultarColaboradorUseCase.ColaboradorAptidao resultado) {
        Colaborador colaborador = resultado.colaborador();
        return new ColaboradorResponse(
                colaborador.getId(),
                colaborador.getNome(),
                colaborador.getMatricula(),
                colaborador.getCargo(),
                colaborador.getDataValidadeAso(),
                colaborador.isAtivo(),
                resultado.statusAso(),
                resultado.apto(),
                resultado.dataReferencia()
        );
    }
}
