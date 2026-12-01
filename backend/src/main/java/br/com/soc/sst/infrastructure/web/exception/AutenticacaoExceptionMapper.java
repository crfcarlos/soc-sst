package br.com.soc.sst.infrastructure.web.exception;

import br.com.soc.sst.domain.exception.AutenticacaoException;
import br.com.soc.sst.infrastructure.web.dto.ErrorResponse;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class AutenticacaoExceptionMapper implements ExceptionMapper<AutenticacaoException> {

    @Override
    public Response toResponse(AutenticacaoException exception) {
        ErrorResponse body = ErrorResponse.of(
                Response.Status.UNAUTHORIZED.getStatusCode(),
                "Unauthorized",
                "FALHA_AUTENTICACAO",
                exception.getMessage()
        );
        return Response.status(Response.Status.UNAUTHORIZED)
                .type(MediaType.APPLICATION_JSON)
                .entity(body)
                .build();
    }
}
