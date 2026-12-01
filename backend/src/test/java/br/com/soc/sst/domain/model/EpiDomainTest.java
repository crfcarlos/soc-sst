package br.com.soc.sst.domain.model;

import br.com.soc.sst.domain.exception.EpiInativoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Regras de domínio - EPI e EntregaEpi")
class EpiDomainTest {

    @Test
    @DisplayName("Deve aprovar disponibilidade de EPI ativo e rejeitar EPI inativo")
    void deveValidarDisponibilidadeDoEpi() {
        Epi epiAtivo = new Epi(UUID.randomUUID(), "EPI-CAP-01", "Capacete Classe B", "CA-31469", true);
        assertDoesNotThrow(epiAtivo::verificarDisponibilidade);

        epiAtivo.inativar();
        EpiInativoException ex = assertThrows(EpiInativoException.class, epiAtivo::verificarDisponibilidade);
        assertEquals("EPI-CAP-01", ex.getCodigo());
    }

    @Test
    @DisplayName("Deve registrar EntregaEpi com status inicial ENTREGUE e permitir devolução/cancelamento")
    void deveRegistrarEntregaEpiEAtualizarStatus() {
        UUID epiId = UUID.randomUUID();
        LocalDateTime agora = LocalDateTime.of(2026, 11, 30, 17, 0);

        EntregaEpi entrega = EntregaEpi.registrar("MAT-1001", epiId, agora);

        assertNotNull(entrega.getId());
        assertEquals("MAT-1001", entrega.getMatriculaColaborador());
        assertEquals(epiId, entrega.getEpiId());
        assertEquals(agora, entrega.getDataEntrega());
        assertEquals(StatusEntregaEpi.ENTREGUE, entrega.getStatus());

        entrega.marcarDevolvido();
        assertEquals(StatusEntregaEpi.DEVOLVIDO, entrega.getStatus());

        entrega.cancelar();
        assertEquals(StatusEntregaEpi.CANCELADO, entrega.getStatus());
    }
}
