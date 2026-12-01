package br.com.soc.sst.infrastructure.web.exception;

import br.com.soc.sst.domain.exception.ColaboradorJaExisteException;
import br.com.soc.sst.infrastructure.web.dto.ErrorResponse;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class ColaboradorJaExisteExceptionMapper implements ExceptionMapper<ColaboradorJaExisteException> {

    @Override
    public Response toResponse(ColaboradorJaExisteException exception) {
        ErrorResponse body = ErrorResponse.of(
                Response.Status.CONFLICT.getStatusCode(),
                "Conflict",
                "COLABORADOR_JA_EXISTE",
                exception.getMessage()
        );
        return Response.status(Response.Status.CONFLICT)
                .type(MediaType.APPLICATION_JSON)
                .entity(body)
                .build();
    }
}
