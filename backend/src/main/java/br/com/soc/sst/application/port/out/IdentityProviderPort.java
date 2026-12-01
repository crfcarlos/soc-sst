package br.com.soc.sst.application.port.out;

import br.com.soc.sst.domain.model.UsuarioAutenticado;

/**
 * Porta de saída para integração com provedores de identidade (base local ou IdP OAuth2 / OIDC).
 */
public interface IdentityProviderPort {

    UsuarioAutenticado autenticarCredenciaisLocais(String usuario, String senha);

    UsuarioAutenticado autenticarOAuth2(String authorizationCode, String redirectUri, String idToken);
}
