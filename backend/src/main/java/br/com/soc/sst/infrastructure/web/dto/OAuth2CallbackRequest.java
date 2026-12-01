package br.com.soc.sst.infrastructure.web.dto;

public record OAuth2CallbackRequest(
        String code,
        String redirectUri,
        String idToken
) {
}
