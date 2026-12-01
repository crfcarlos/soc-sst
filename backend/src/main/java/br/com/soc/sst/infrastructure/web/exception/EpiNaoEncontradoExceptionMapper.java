package br.com.soc.sst.infrastructure.web.exception;

import br.com.soc.sst.domain.exception.EpiNaoEncontradoException;
import br.com.soc.sst.infrastructure.web.dto.ErrorResponse;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class EpiNaoEncontradoExceptionMapper implements ExceptionMapper<EpiNaoEncontradoException> {

    @Override
    public Response toResponse(EpiNaoEncontradoException exception) {
        ErrorResponse body = ErrorResponse.of(
                Response.Status.NOT_FOUND.getStatusCode(),
                "Not Found",
                "EPI_NAO_ENCONTRADO",
                exception.getMessage()
        );
        return Response.status(Response.Status.NOT_FOUND)
                .type(MediaType.APPLICATION_JSON)
                .entity(body)
                .build();
    }
}
