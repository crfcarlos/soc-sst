package br.com.soc.sst.infrastructure.messaging.aws;

import br.com.soc.sst.domain.event.EntregaEpiRealizadaEvent;

/**
 * Serializador JSON padronizado para eventos de entrega de EPI publicados no AWS SNS/SQS.
 */
final class EntregaEpiEventJsonSerializer {

    private EntregaEpiEventJsonSerializer() {
    }

    static String toJson(EntregaEpiRealizadaEvent evento) {
        return "{"
                + "\"eventType\":\"ENTREGA_EPI_REALIZADA\","
                + "\"eventoId\":\"" + evento.eventoId() + "\","
                + "\"entregaId\":\"" + evento.entregaId() + "\","
                + "\"matriculaColaborador\":\"" + escape(evento.matriculaColaborador()) + "\","
                + "\"nomeColaborador\":\"" + escape(evento.nomeColaborador()) + "\","
                + "\"epiId\":\"" + evento.epiId() + "\","
                + "\"codigoEpi\":\"" + escape(evento.codigoEpi()) + "\","
                + "\"caEpi\":\"" + escape(evento.caEpi()) + "\","
                + "\"dataEntrega\":\"" + evento.dataEntrega() + "\","
                + "\"status\":\"" + evento.status().name() + "\","
                + "\"ocorridoEm\":\"" + evento.ocorridoEm() + "\""
                + "}";
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
