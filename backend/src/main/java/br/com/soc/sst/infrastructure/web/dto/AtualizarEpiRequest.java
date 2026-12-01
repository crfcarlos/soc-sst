package br.com.soc.sst.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;

public record AtualizarEpiRequest(
        @NotBlank(message = "A descrição do EPI é obrigatória")
        String descricao,

        @NotBlank(message = "O Certificado de Aprovação (CA) é obrigatório")
        String ca
) {
}
