package br.com.soc.sst.infrastructure.persistence.mysql.mapper;

import br.com.soc.sst.domain.model.Colaborador;
import br.com.soc.sst.domain.model.EntregaEpi;
import br.com.soc.sst.domain.model.Epi;
import br.com.soc.sst.domain.model.StatusEntregaEpi;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JpaMappersTest {

    @Test
    void deveMapearEntidadesDeDominioEPersistenciaSemPerdaDeDados() {
        Colaborador colaborador = new Colaborador(
                UUID.randomUUID(), "Ana Paula", "MAT-1001", "Técnica SST", LocalDate.of(2027, 1, 10), true
        );
        Colaborador colaboradorMapeado = ColaboradorJpaMapper.toDomain(ColaboradorJpaMapper.toEntity(colaborador));
        assertEquals(colaborador.getId(), colaboradorMapeado.getId());
        assertEquals(colaborador.getMatricula(), colaboradorMapeado.getMatricula());
        assertEquals(colaborador.getDataValidadeAso(), colaboradorMapeado.getDataValidadeAso());

        Epi epi = new Epi(UUID.randomUUID(), "EPI-CAP-01", "Capacete Classe B", "CA-31469", true);
        Epi epiMapeado = EpiJpaMapper.toDomain(EpiJpaMapper.toEntity(epi));
        assertEquals(epi.getId(), epiMapeado.getId());
        assertEquals(epi.getCa(), epiMapeado.getCa());

        EntregaEpi entrega = new EntregaEpi(
                UUID.randomUUID(), "MAT-1001", epi.getId(), LocalDateTime.of(2026, 11, 30, 15, 0), StatusEntregaEpi.ENTREGUE
        );
        EntregaEpi entregaMapeada = EntregaEpiJpaMapper.toDomain(EntregaEpiJpaMapper.toEntity(entrega));
        assertEquals(entrega.getId(), entregaMapeada.getId());
        assertEquals(entrega.getEpiId(), entregaMapeada.getEpiId());
        assertEquals(entrega.getStatus(), entregaMapeada.getStatus());
    }
}
