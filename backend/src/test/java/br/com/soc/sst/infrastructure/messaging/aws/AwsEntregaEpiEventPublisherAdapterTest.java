package br.com.soc.sst.infrastructure.messaging.aws;

import br.com.soc.sst.domain.event.EntregaEpiRealizadaEvent;
import br.com.soc.sst.domain.model.StatusEntregaEpi;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AwsEntregaEpiEventPublisherAdapterTest {

    @Test
    void devePublicarEmModoLocalSeguroQuandoConfiguradoComoLocalOuSemDestinoAws() {
        AwsEntregaEpiEventPublisherAdapter adapter = new AwsEntregaEpiEventPublisherAdapter(
                "SNS",
                "sa-east-1",
                "",
                "",
                ""
        );

        assertEquals(AwsEntregaEpiEventPublisherAdapter.ModoPublicacao.LOCAL, adapter.getModoEfetivo());

        EntregaEpiRealizadaEvent evento = new EntregaEpiRealizadaEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "MAT-1001",
                "Ana Paula Souza",
                UUID.randomUUID(),
                "EPI-CAP-01",
                "CA-31469",
                LocalDateTime.of(2026, 11, 30, 16, 30),
                StatusEntregaEpi.ENTREGUE,
                Instant.parse("2026-11-30T16:30:00Z")
        );

        adapter.publicar(evento);

        assertEquals(1, adapter.getEventosPublicadosLocalmente().size());
        String json = adapter.getEventosPublicadosLocalmente().get(0);
        assertTrue(json.contains("\"eventType\":\"ENTREGA_EPI_REALIZADA\""));
        assertTrue(json.contains("\"matriculaColaborador\":\"MAT-1001\""));
        assertTrue(json.contains("\"caEpi\":\"CA-31469\""));
    }
}
