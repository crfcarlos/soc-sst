package br.com.soc.sst.infrastructure.web.security;

import br.com.soc.sst.infrastructure.web.dto.ErrorResponse;
import jakarta.annotation.Priority;
import jakarta.annotation.security.DenyAll;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.ext.Provider;

import java.lang.reflect.Method;
import java.util.Arrays;

/**
 * Filtro JAX-RS que aplica @RolesAllowed, @DenyAll e @PermitAll sobre o
 * SecurityContext populado pelo MicroProfile JWT / Jakarta Security no WildFly,
 * dispensando configurações legadas em web.xml.
 */
@Provider
@Priority(Priorities.AUTHORIZATION)
public class RoleAuthorizationFilter implements ContainerRequestFilter {

    @Context
    private ResourceInfo resourceInfo;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        Method method = resourceInfo.getResourceMethod();
        Class<?> resourceClass = resourceInfo.getResourceClass();

        if (method == null || resourceClass == null) {
            return;
        }

        if (method.isAnnotationPresent(PermitAll.class)) {
            return;
        }

        if (method.isAnnotationPresent(DenyAll.class)) {
            abort(requestContext, Response.Status.FORBIDDEN, "ACESSO_NEGADO", "Acesso negado a este recurso.");
            return;
        }

        RolesAllowed rolesAllowed = method.getAnnotation(RolesAllowed.class);
        if (rolesAllowed == null) {
            if (resourceClass.isAnnotationPresent(PermitAll.class)) {
                return;
            }
            if (resourceClass.isAnnotationPresent(DenyAll.class)) {
                abort(requestContext, Response.Status.FORBIDDEN, "ACESSO_NEGADO", "Acesso negado a este recurso.");
                return;
            }
            rolesAllowed = resourceClass.getAnnotation(RolesAllowed.class);
        }

        if (rolesAllowed == null) {
            return;
        }

        SecurityContext securityContext = requestContext.getSecurityContext();
        if (securityContext == null || securityContext.getUserPrincipal() == null) {
            abort(
                    requestContext,
                    Response.Status.UNAUTHORIZED,
                    "NAO_AUTENTICADO",
                    "Token JWT ausente ou inválido."
            );
            return;
        }

        boolean autorizado = Arrays.stream(rolesAllowed.value())
                .anyMatch(securityContext::isUserInRole);

        if (!autorizado) {
            abort(
                    requestContext,
                    Response.Status.FORBIDDEN,
                    "ACESSO_NEGADO",
                    "Usuário autenticado não possui permissão para acessar este recurso."
            );
        }
    }

    private static void abort(
            ContainerRequestContext requestContext,
            Response.Status status,
            String code,
            String message
    ) {
        ErrorResponse error = ErrorResponse.of(status.getStatusCode(), status.getReasonPhrase(), code, message);
        requestContext.abortWith(
                Response.status(status)
                        .type(MediaType.APPLICATION_JSON)
                        .entity(error)
                        .build()
        );
    }
}
