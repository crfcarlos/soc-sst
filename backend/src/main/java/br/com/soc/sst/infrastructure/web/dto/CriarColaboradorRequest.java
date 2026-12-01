package br.com.soc.sst.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CriarColaboradorRequest(
        @NotBlank(message = "A matrícula do colaborador é obrigatória")
        String matricula,

        @NotBlank(message = "O nome do colaborador é obrigatório")
        String nome,

        @NotBlank(message = "O cargo do colaborador é obrigatório")
        String cargo,

        @NotNull(message = "A data de validade do ASO é obrigatória")
        LocalDate dataValidadeAso,

        Boolean ativo
) {
    public boolean isAtivoOuPadrao() {
        return ativo == null || ativo;
    }
}
