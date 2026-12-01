package br.com.soc.sst.infrastructure.web.exception;

import br.com.soc.sst.domain.exception.AsoVencidoException;
import br.com.soc.sst.infrastructure.web.dto.ErrorResponse;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class AsoVencidoExceptionMapper implements ExceptionMapper<AsoVencidoException> {

    private static final int UNPROCESSABLE_ENTITY = 422;

    @Override
    public Response toResponse(AsoVencidoException exception) {
        ErrorResponse body = ErrorResponse.of(
                UNPROCESSABLE_ENTITY,
                "Unprocessable Entity",
                "ASO_VENCIDO",
                exception.getMessage()
        );
        return Response.status(UNPROCESSABLE_ENTITY)
                .type(MediaType.APPLICATION_JSON)
                .entity(body)
                .build();
    }
}
