package br.com.soc.sst.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record RegistrarEntregaEpiRequest(
        @NotBlank(message = "A matrícula do colaborador é obrigatória")
        String matriculaColaborador,

        @NotNull(message = "O identificador do EPI (epiId) é obrigatório")
        UUID epiId
) {
}
