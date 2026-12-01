package br.com.soc.sst.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;

public record CriarEpiRequest(
        @NotBlank(message = "O código do EPI é obrigatório")
        String codigo,

        @NotBlank(message = "A descrição do EPI é obrigatória")
        String descricao,

        @NotBlank(message = "O Certificado de Aprovação (CA) é obrigatório")
        String ca,

        Boolean ativo
) {
    public boolean isAtivoOuPadrao() {
        return ativo == null || ativo;
    }
}
