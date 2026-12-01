package br.com.soc.sst.infrastructure.web.exception;

import br.com.soc.sst.domain.exception.ColaboradorNaoEncontradoException;
import br.com.soc.sst.infrastructure.web.dto.ErrorResponse;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class ColaboradorNaoEncontradoExceptionMapper implements ExceptionMapper<ColaboradorNaoEncontradoException> {

    @Override
    public Response toResponse(ColaboradorNaoEncontradoException exception) {
        ErrorResponse body = ErrorResponse.of(
                Response.Status.NOT_FOUND.getStatusCode(),
                "Not Found",
                "COLABORADOR_NAO_ENCONTRADO",
                exception.getMessage()
        );
        return Response.status(Response.Status.NOT_FOUND)
                .type(MediaType.APPLICATION_JSON)
                .entity(body)
                .build();
    }
}
