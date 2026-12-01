package br.com.soc.sst.application.service;

import br.com.soc.sst.application.port.in.ConsultarColaboradorUseCase;
import br.com.soc.sst.application.port.in.ConsultarColaboradorUseCase.ColaboradorAptidao;
import br.com.soc.sst.application.port.in.ConsultarEntregasEpiUseCase;
import br.com.soc.sst.application.port.in.RegistrarEntregaEpiUseCase;
import br.com.soc.sst.application.port.in.RegistrarEntregaEpiUseCase.EntregaEpiResultado;
import br.com.soc.sst.application.port.in.RegistrarEntregaEpiUseCase.RegistrarEntregaEpiCommand;
import br.com.soc.sst.application.port.out.ColaboradorAptidaoCachePort;
import br.com.soc.sst.application.port.out.ColaboradorRepositoryPort;
import br.com.soc.sst.application.port.out.EntregaEpiEventPublisherPort;
import br.com.soc.sst.application.port.out.EntregaEpiRepositoryPort;
import br.com.soc.sst.application.port.out.EpiRepositoryPort;
import br.com.soc.sst.domain.event.EntregaEpiRealizadaEvent;
import br.com.soc.sst.domain.exception.AsoVencidoException;
import br.com.soc.sst.domain.exception.ColaboradorInativoException;
import br.com.soc.sst.domain.exception.ColaboradorNaoEncontradoException;
import br.com.soc.sst.domain.exception.EpiInativoException;
import br.com.soc.sst.domain.exception.EpiNaoEncontradoException;
import br.com.soc.sst.domain.model.Colaborador;
import br.com.soc.sst.domain.model.EntregaEpi;
import br.com.soc.sst.domain.model.Epi;
import br.com.soc.sst.domain.model.StatusAso;
import br.com.soc.sst.domain.model.StatusEntregaEpi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Caso de uso - RegistrarEntregaEpiUseCase e integração com portas")
class RegistrarEntregaEpiServiceTest {

    private static final Instant INSTANT_FIXO = Instant.parse("2026-11-30T17:30:00Z");
    private static final Clock CLOCK_FIXO = Clock.fixed(INSTANT_FIXO, ZoneOffset.UTC);
    private static final LocalDate HOJE = LocalDate.of(2026, 11, 30);
    private static final UUID EPI_ATIVO_ID = UUID.fromString("22222222-2222-2222-2222-222222222201");
    private static final UUID EPI_INATIVO_ID = UUID.fromString("22222222-2222-2222-2222-222222222203");

    @Mock
    private ColaboradorRepositoryPort colaboradorRepository;

    @Mock
    private ColaboradorAptidaoCachePort aptidaoCache;

    @Mock
    private EpiRepositoryPort epiRepository;

    @Mock
    private EntregaEpiRepositoryPort entregaEpiRepository;

    @Mock
    private EntregaEpiEventPublisherPort eventPublisher;

    private RegistrarEntregaEpiUseCase registrarEntregaEpiUseCase;
    private ConsultarEntregasEpiUseCase consultarEntregasEpiUseCase;

    @BeforeEach
    void setUp() {
        ConsultarColaboradorUseCase consultarColaboradorUseCase = new ConsultarColaboradorService(
                colaboradorRepository,
                aptidaoCache,
                CLOCK_FIXO
        );
        registrarEntregaEpiUseCase = new RegistrarEntregaEpiService(
                consultarColaboradorUseCase,
                epiRepository,
                entregaEpiRepository,
                eventPublisher,
                CLOCK_FIXO
        );
        consultarEntregasEpiUseCase = new ConsultarEntregasEpiService(
                colaboradorRepository,
                entregaEpiRepository
        );
    }

    @Test
    @DisplayName("Deve registrar entrega com sucesso quando ASO está VALIDO e publicar evento de notificação")
    void deveRegistrarEntregaComSucessoEPublicarEventoQuandoAsoValido() {
        Colaborador colaborador = new Colaborador(
                UUID.randomUUID(), "Ana Paula Souza", "MAT-1001", "Técnica SST", HOJE.plusMonths(6), true
        );
        Epi epi = new Epi(EPI_ATIVO_ID, "EPI-CAP-01", "Capacete Classe B", "CA-31469", true);

        when(aptidaoCache.buscarPorMatricula("MAT-1001")).thenReturn(Optional.empty());
        when(colaboradorRepository.buscarPorMatricula("MAT-1001")).thenReturn(Optional.of(colaborador));
        when(epiRepository.buscarPorId(EPI_ATIVO_ID)).thenReturn(Optional.of(epi));
        when(entregaEpiRepository.salvar(any(EntregaEpi.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EntregaEpiResultado resultado = registrarEntregaEpiUseCase.registrar(
                new RegistrarEntregaEpiCommand("MAT-1001", EPI_ATIVO_ID)
        );

        assertNotNull(resultado.entrega().getId());
        assertEquals("MAT-1001", resultado.entrega().getMatriculaColaborador());
        assertEquals(EPI_ATIVO_ID, resultado.entrega().getEpiId());
        assertEquals(StatusEntregaEpi.ENTREGUE, resultado.entrega().getStatus());
        assertEquals(LocalDateTime.of(2026, 11, 30, 17, 30), resultado.entrega().getDataEntrega());
        assertEquals("Ana Paula Souza", resultado.nomeColaborador());

        ArgumentCaptor<EntregaEpi> entregaCaptor = ArgumentCaptor.forClass(EntregaEpi.class);
        ArgumentCaptor<EntregaEpiRealizadaEvent> eventoCaptor = ArgumentCaptor.forClass(EntregaEpiRealizadaEvent.class);

        InOrder ordem = inOrder(aptidaoCache, colaboradorRepository, epiRepository, entregaEpiRepository, eventPublisher);
        ordem.verify(aptidaoCache).buscarPorMatricula("MAT-1001");
        ordem.verify(colaboradorRepository).buscarPorMatricula("MAT-1001");
        ordem.verify(aptidaoCache).armazenar(eq("MAT-1001"), any(ColaboradorAptidao.class));
        ordem.verify(epiRepository).buscarPorId(EPI_ATIVO_ID);
        ordem.verify(entregaEpiRepository).salvar(entregaCaptor.capture());
        ordem.verify(eventPublisher).publicar(eventoCaptor.capture());

        EntregaEpiRealizadaEvent evento = eventoCaptor.getValue();
        assertEquals(entregaCaptor.getValue().getId(), evento.entregaId());
        assertEquals("MAT-1001", evento.matriculaColaborador());
        assertEquals("EPI-CAP-01", evento.codigoEpi());
        assertEquals("CA-31469", evento.caEpi());
        assertEquals(INSTANT_FIXO, evento.ocorridoEm());
    }

    @Test
    @DisplayName("Deve aproveitar cache de aptidão válido evitando consulta ao repositório de colaborador")
    void deveUsarCacheDeAptidaoValidoAoRegistrarEntrega() {
        Colaborador colaborador = new Colaborador(
                UUID.randomUUID(), "Ana Paula Souza", "MAT-1001", "Técnica SST", HOJE.plusMonths(6), true
        );
        ColaboradorAptidao emCache = new ColaboradorAptidao(colaborador, StatusAso.VALIDO, true, HOJE);
        Epi epi = new Epi(EPI_ATIVO_ID, "EPI-CAP-01", "Capacete Classe B", "CA-31469", true);

        when(aptidaoCache.buscarPorMatricula("MAT-1001")).thenReturn(Optional.of(emCache));
        when(epiRepository.buscarPorId(EPI_ATIVO_ID)).thenReturn(Optional.of(epi));
        when(entregaEpiRepository.salvar(any(EntregaEpi.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EntregaEpiResultado resultado = registrarEntregaEpiUseCase.registrar(
                new RegistrarEntregaEpiCommand("MAT-1001", EPI_ATIVO_ID)
        );

        assertEquals(StatusEntregaEpi.ENTREGUE, resultado.entrega().getStatus());
        verifyNoInteractions(colaboradorRepository);
        verify(entregaEpiRepository).salvar(any(EntregaEpi.class));
        verify(eventPublisher).publicar(any(EntregaEpiRealizadaEvent.class));
    }

    @Test
    @DisplayName("Deve bloquear entrega com AsoVencidoException quando ASO estiver VENCIDO sem persistir nem notificar")
    void deveBloquearEntregaQuandoAsoVencidoSemPersistirNemNotificar() {
        LocalDate validadeVencida = HOJE.minusDays(15);
        Colaborador colaboradorComAsoVencido = new Colaborador(
                UUID.randomUUID(), "Carlos Eduardo", "MAT-1002", "Operador de Caldeira", validadeVencida, true
        );

        when(aptidaoCache.buscarPorMatricula("MAT-1002")).thenReturn(Optional.empty());
        when(colaboradorRepository.buscarPorMatricula("MAT-1002")).thenReturn(Optional.of(colaboradorComAsoVencido));

        AsoVencidoException ex = assertThrows(
                AsoVencidoException.class,
                () -> registrarEntregaEpiUseCase.registrar(new RegistrarEntregaEpiCommand("MAT-1002", EPI_ATIVO_ID))
        );

        assertEquals("MAT-1002", ex.getMatricula());
        assertEquals(validadeVencida, ex.getDataValidadeAso());

        verify(entregaEpiRepository, never()).salvar(any());
        verify(eventPublisher, never()).publicar(any());
        verifyNoInteractions(epiRepository, entregaEpiRepository, eventPublisher);
    }

    @Test
    @DisplayName("Deve falhar para colaborador inexistente sem efeitos colaterais em cache, persistência ou mensageria")
    void deveFalharParaColaboradorInexistenteSemEfeitosColaterais() {
        when(aptidaoCache.buscarPorMatricula("MAT-9999")).thenReturn(Optional.empty());
        when(colaboradorRepository.buscarPorMatricula("MAT-9999")).thenReturn(Optional.empty());

        assertThrows(
                ColaboradorNaoEncontradoException.class,
                () -> registrarEntregaEpiUseCase.registrar(new RegistrarEntregaEpiCommand("MAT-9999", EPI_ATIVO_ID))
        );

        verify(aptidaoCache, never()).armazenar(any(), any());
        verifyNoInteractions(epiRepository, entregaEpiRepository, eventPublisher);
    }

    @Test
    @DisplayName("Deve falhar para colaborador inativo sem efeitos colaterais nas portas de escrita e notificação")
    void deveFalharParaColaboradorInativoSemEfeitosColaterais() {
        Colaborador colaboradorInativo = new Colaborador(
                UUID.randomUUID(), "Mariana Costa", "MAT-1003", "Engenheira SST", HOJE.plusYears(1), false
        );

        when(aptidaoCache.buscarPorMatricula("MAT-1003")).thenReturn(Optional.empty());
        when(colaboradorRepository.buscarPorMatricula("MAT-1003")).thenReturn(Optional.of(colaboradorInativo));

        assertThrows(
                ColaboradorInativoException.class,
                () -> registrarEntregaEpiUseCase.registrar(new RegistrarEntregaEpiCommand("MAT-1003", EPI_ATIVO_ID))
        );

        verifyNoInteractions(epiRepository, entregaEpiRepository, eventPublisher);
    }

    @Test
    @DisplayName("Deve falhar para EPI inexistente ou inativo sem persistir entrega nem publicar evento")
    void deveFalharParaEpiInexistenteOuInativoSemPersistirNemNotificar() {
        Colaborador colaborador = new Colaborador(
                UUID.randomUUID(), "Ana Paula Souza", "MAT-1001", "Técnica SST", HOJE.plusMonths(6), true
        );
        ColaboradorAptidao emCache = new ColaboradorAptidao(colaborador, StatusAso.VALIDO, true, HOJE);
        UUID epiDesconhecido = UUID.randomUUID();
        Epi epiInativo = new Epi(EPI_INATIVO_ID, "EPI-OCU-99", "Óculos Inativo", "CA-10294", false);

        when(aptidaoCache.buscarPorMatricula("MAT-1001")).thenReturn(Optional.of(emCache));
        when(epiRepository.buscarPorId(epiDesconhecido)).thenReturn(Optional.empty());
        when(epiRepository.buscarPorId(EPI_INATIVO_ID)).thenReturn(Optional.of(epiInativo));

        assertThrows(
                EpiNaoEncontradoException.class,
                () -> registrarEntregaEpiUseCase.registrar(new RegistrarEntregaEpiCommand("MAT-1001", epiDesconhecido))
        );
        assertThrows(
                EpiInativoException.class,
                () -> registrarEntregaEpiUseCase.registrar(new RegistrarEntregaEpiCommand("MAT-1001", EPI_INATIVO_ID))
        );

        verifyNoInteractions(entregaEpiRepository, eventPublisher);
    }

    @Test
    @DisplayName("Deve listar histórico de entregas por matrícula existente e lançar exceção para matrícula inexistente")
    void deveConsultarHistoricoDeEntregasPorMatricula() {
        Colaborador colaborador = new Colaborador(
                UUID.randomUUID(), "Ana Paula Souza", "MAT-1001", "Técnica SST", HOJE.plusMonths(6), true
        );
        EntregaEpi entrega = EntregaEpi.registrar("MAT-1001", EPI_ATIVO_ID, LocalDateTime.of(2026, 11, 30, 17, 0));

        when(colaboradorRepository.buscarPorMatricula("MAT-1001")).thenReturn(Optional.of(colaborador));
        when(entregaEpiRepository.buscarPorMatriculaColaborador("MAT-1001")).thenReturn(List.of(entrega));
        when(colaboradorRepository.buscarPorMatricula("MAT-9999")).thenReturn(Optional.empty());

        List<EntregaEpi> historico = consultarEntregasEpiUseCase.listarPorMatricula("MAT-1001");
        assertEquals(1, historico.size());
        assertEquals(entrega.getId(), historico.get(0).getId());

        assertThrows(
                ColaboradorNaoEncontradoException.class,
                () -> consultarEntregasEpiUseCase.listarPorMatricula("MAT-9999")
        );
        verify(entregaEpiRepository, never()).buscarPorMatriculaColaborador("MAT-9999");
    }
}
