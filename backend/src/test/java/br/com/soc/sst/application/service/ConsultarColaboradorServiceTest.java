package br.com.soc.sst.application.service;

import br.com.soc.sst.application.port.in.ConsultarColaboradorUseCase.ColaboradorAptidao;
import br.com.soc.sst.application.port.out.ColaboradorAptidaoCachePort;
import br.com.soc.sst.application.port.out.ColaboradorRepositoryPort;
import br.com.soc.sst.domain.exception.AsoVencidoException;
import br.com.soc.sst.domain.exception.ColaboradorNaoEncontradoException;
import br.com.soc.sst.domain.model.Colaborador;
import br.com.soc.sst.domain.model.StatusAso;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Caso de uso - ConsultarColaboradorUseCase (com cache e validação de ASO)")
class ConsultarColaboradorServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-11-30T12:00:00Z"),
            ZoneOffset.UTC
    );
    private static final LocalDate HOJE = LocalDate.of(2026, 11, 30);

    @Mock
    private ColaboradorRepositoryPort repository;

    @Mock
    private ColaboradorAptidaoCachePort cache;

    private ConsultarColaboradorService service;

    @BeforeEach
    void setUp() {
        service = new ConsultarColaboradorService(repository, cache, FIXED_CLOCK);
    }

    @Test
    @DisplayName("Deve consultar repositório em cache miss, armazenar no cache e aprovar colaborador apto")
    void deveRetornarColaboradorAptoQuandoAsoValido() {
        Colaborador colaborador = new Colaborador(
                UUID.randomUUID(), "João Pedro", "MAT-2001", "Eletricista NR-10", LocalDate.of(2027, 3, 15), true
        );
        when(cache.buscarPorMatricula("MAT-2001")).thenReturn(Optional.empty());
        when(repository.buscarPorMatricula("MAT-2001")).thenReturn(Optional.of(colaborador));

        ColaboradorAptidao resultado = service.consultarVerificandoAptidao("MAT-2001");

        assertEquals(StatusAso.VALIDO, resultado.statusAso());
        assertTrue(resultado.apto());
        assertEquals("João Pedro", resultado.colaborador().getNome());

        verify(repository).buscarPorMatricula("MAT-2001");
        verify(cache).armazenar(eq("MAT-2001"), any(ColaboradorAptidao.class));
    }

    @Test
    @DisplayName("Deve retornar projeção do cache sem consultar repositório quando data de referência coincidir")
    void deveRetornarDoCacheQuandoHitNaMesmaData() {
        Colaborador colaborador = new Colaborador(
                UUID.randomUUID(), "João Pedro", "MAT-2001", "Eletricista NR-10", LocalDate.of(2027, 3, 15), true
        );
        ColaboradorAptidao emCache = new ColaboradorAptidao(colaborador, StatusAso.VALIDO, true, HOJE);
        when(cache.buscarPorMatricula("MAT-2001")).thenReturn(Optional.of(emCache));

        ColaboradorAptidao resultado = service.consultarPorMatricula("MAT-2001");

        assertEquals(emCache, resultado);
        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("Deve informar status VENCIDO na consulta padrão e lançar AsoVencidoException ao exigir aptidão")
    void deveInformarStatusVencidoNaConsultaPadraoELancarExcecaoAoExigirAptidao() {
        Colaborador colaborador = new Colaborador(
                UUID.randomUUID(), "Fernanda Alves", "MAT-2002", "Operadora", LocalDate.of(2026, 11, 10), true
        );
        when(cache.buscarPorMatricula("MAT-2002")).thenReturn(Optional.empty());
        when(repository.buscarPorMatricula("MAT-2002")).thenReturn(Optional.of(colaborador));

        ColaboradorAptidao consulta = service.consultarPorMatricula("MAT-2002");

        assertEquals(StatusAso.VENCIDO, consulta.statusAso());
        assertFalse(consulta.apto());

        assertThrows(AsoVencidoException.class, () -> service.consultarVerificandoAptidao("MAT-2002"));
    }

    @Test
    @DisplayName("Deve lançar ColaboradorNaoEncontradoException sem gravar no cache quando matrícula não existir")
    void deveLancarExcecaoQuandoMatriculaNaoEncontrada() {
        when(cache.buscarPorMatricula("MAT-9999")).thenReturn(Optional.empty());
        when(repository.buscarPorMatricula("MAT-9999")).thenReturn(Optional.empty());

        assertThrows(ColaboradorNaoEncontradoException.class, () -> service.consultarPorMatricula("MAT-9999"));
        verify(cache, never()).armazenar(any(), any());
    }
}
