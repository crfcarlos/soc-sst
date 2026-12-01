package br.com.soc.sst.infrastructure.config;

import jakarta.annotation.security.DeclareRoles;
import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;
import org.eclipse.microprofile.auth.LoginConfig;

/**
 * Configuração raiz JAX-RS e ativação de autenticação MicroProfile JWT no WildFly.
 * Dispensa web.xml legado ao utilizar anotações Jakarta EE 10 + MicroProfile JWT.
 */
@ApplicationPath("/api")
@LoginConfig(authMethod = "MP-JWT")
@DeclareRoles({"SST_USER", "SST_ADMIN"})
public class SstApplication extends Application {
}
