package br.com.soc.sst.application.port.out;

import br.com.soc.sst.domain.event.EntregaEpiRealizadaEvent;

/**
 * Porta de saída para publicação assíncrona de eventos de entrega de EPI.
 */
public interface EntregaEpiEventPublisherPort {

    void publicar(EntregaEpiRealizadaEvent evento);
}
