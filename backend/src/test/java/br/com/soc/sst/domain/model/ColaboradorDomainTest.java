package br.com.soc.sst.domain.model;

import br.com.soc.sst.domain.exception.AsoVencidoException;
import br.com.soc.sst.domain.exception.ColaboradorInativoException;
import br.com.soc.sst.domain.exception.DomainException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Regras de domínio - Colaborador e validação de ASO")
class ColaboradorDomainTest {

    private static final LocalDate DATA_ATUAL = LocalDate.of(2026, 11, 30);

    @ParameterizedTest(name = "Validade em +{0} dia(s) deve resultar em StatusAso.VALIDO")
    @ValueSource(longs = {0, 1, 30, 365})
    @DisplayName("Deve considerar ASO VALIDO para data atual e datas futuras")
    void deveConsiderarAsoValidoParaDataAtualEDatasFuturas(long diasAFrente) {
        LocalDate dataValidade = DATA_ATUAL.plusDays(diasAFrente);

        StatusAso status = StatusAso.avaliar(dataValidade, DATA_ATUAL);

        assertEquals(StatusAso.VALIDO, status);
        assertTrue(status.isValido());
        assertFalse(status.isVencido());
    }

    @ParameterizedTest(name = "Validade em -{0} dia(s) deve resultar em StatusAso.VENCIDO")
    @ValueSource(longs = {1, 15, 180})
    @DisplayName("Deve considerar ASO VENCIDO para datas passadas")
    void deveConsiderarAsoVencidoParaDatasPassadas(long diasAtras) {
        LocalDate dataValidade = DATA_ATUAL.minusDays(diasAtras);

        StatusAso status = StatusAso.avaliar(dataValidade, DATA_ATUAL);

        assertEquals(StatusAso.VENCIDO, status);
        assertTrue(status.isVencido());
        assertFalse(status.isValido());
    }

    @Test
    @DisplayName("Deve aprovar aptidão para colaborador ativo com ASO vencendo na data atual ou futura")
    void deveAprovarAptidaoParaColaboradorAtivoComAsoValido() {
        Colaborador colaboradorHoje = novoColaborador("MAT-1001", DATA_ATUAL, true);
        Colaborador colaboradorFuturo = novoColaborador("MAT-1002", DATA_ATUAL.plusMonths(6), true);

        assertEquals(StatusAso.VALIDO, colaboradorHoje.statusAso(DATA_ATUAL));
        assertTrue(colaboradorHoje.estaApto(DATA_ATUAL));
        assertDoesNotThrow(() -> colaboradorHoje.verificarAptidao(DATA_ATUAL));

        assertEquals(StatusAso.VALIDO, colaboradorFuturo.statusAso(DATA_ATUAL));
        assertTrue(colaboradorFuturo.estaApto(DATA_ATUAL));
        assertDoesNotThrow(() -> colaboradorFuturo.verificarAptidao(DATA_ATUAL));
    }

    @Test
    @DisplayName("Deve lançar AsoVencidoException com matrícula, data de validade e mensagem detalhada")
    void deveLancarAsoVencidoExceptionQuandoAsoEstiverVencido() {
        LocalDate validadeVencida = DATA_ATUAL.minusDays(5);
        Colaborador colaborador = novoColaborador("MAT-2002", validadeVencida, true);

        assertEquals(StatusAso.VENCIDO, colaborador.statusAso(DATA_ATUAL));
        assertFalse(colaborador.estaApto(DATA_ATUAL));

        AsoVencidoException ex = assertThrows(
                AsoVencidoException.class,
                () -> colaborador.verificarAptidao(DATA_ATUAL)
        );

        assertInstanceOf(DomainException.class, ex);
        assertEquals("MAT-2002", ex.getMatricula());
        assertEquals(validadeVencida, ex.getDataValidadeAso());
        assertTrue(ex.getMessage().contains("MAT-2002"));
        assertTrue(ex.getMessage().contains(validadeVencida.toString()));
    }

    @Test
    @DisplayName("Deve permitir retomar aptidão após renovação do ASO")
    void deveRetomarAptidaoAposRenovacaoDoAso() {
        Colaborador colaborador = novoColaborador("MAT-3001", DATA_ATUAL.minusDays(10), true);
        assertThrows(AsoVencidoException.class, () -> colaborador.verificarAptidao(DATA_ATUAL));

        colaborador.renovarAso(DATA_ATUAL.plusYears(1));

        assertEquals(StatusAso.VALIDO, colaborador.statusAso(DATA_ATUAL));
        assertTrue(colaborador.estaApto(DATA_ATUAL));
        assertDoesNotThrow(() -> colaborador.verificarAptidao(DATA_ATUAL));
    }

    @Test
    @DisplayName("Deve lançar ColaboradorInativoException quando colaborador estiver inativo mesmo com ASO válido")
    void deveLancarColaboradorInativoExceptionQuandoColaboradorInativo() {
        Colaborador colaborador = novoColaborador("MAT-4001", DATA_ATUAL.plusDays(90), false);

        assertFalse(colaborador.estaApto(DATA_ATUAL));
        ColaboradorInativoException ex = assertThrows(
                ColaboradorInativoException.class,
                () -> colaborador.verificarAptidao(DATA_ATUAL)
        );
        assertEquals("MAT-4001", ex.getMatricula());
    }

    private static Colaborador novoColaborador(String matricula, LocalDate validadeAso, boolean ativo) {
        return new Colaborador(
                UUID.randomUUID(),
                "Colaborador Teste",
                matricula,
                "Técnico em SST",
                validadeAso,
                ativo
        );
    }
}
