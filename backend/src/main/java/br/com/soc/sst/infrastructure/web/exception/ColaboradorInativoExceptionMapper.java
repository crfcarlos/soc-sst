package br.com.soc.sst.infrastructure.web.exception;

import br.com.soc.sst.domain.exception.ColaboradorInativoException;
import br.com.soc.sst.infrastructure.web.dto.ErrorResponse;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class ColaboradorInativoExceptionMapper implements ExceptionMapper<ColaboradorInativoException> {

    private static final int UNPROCESSABLE_ENTITY = 422;

    @Override
    public Response toResponse(ColaboradorInativoException exception) {
        ErrorResponse body = ErrorResponse.of(
                UNPROCESSABLE_ENTITY,
                "Unprocessable Entity",
                "COLABORADOR_INATIVO",
                exception.getMessage()
        );
        return Response.status(UNPROCESSABLE_ENTITY)
                .type(MediaType.APPLICATION_JSON)
                .entity(body)
                .build();
    }
}
