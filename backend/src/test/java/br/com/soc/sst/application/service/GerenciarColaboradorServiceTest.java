package br.com.soc.sst.application.service;

import br.com.soc.sst.application.port.in.ConsultarColaboradorUseCase.ColaboradorAptidao;
import br.com.soc.sst.application.port.in.GerenciarColaboradorUseCase;
import br.com.soc.sst.application.port.in.GerenciarColaboradorUseCase.AtualizarColaboradorCommand;
import br.com.soc.sst.application.port.in.GerenciarColaboradorUseCase.CriarColaboradorCommand;
import br.com.soc.sst.application.port.out.ColaboradorAptidaoCachePort;
import br.com.soc.sst.application.port.out.ColaboradorRepositoryPort;
import br.com.soc.sst.domain.exception.ColaboradorJaExisteException;
import br.com.soc.sst.domain.exception.ColaboradorNaoEncontradoException;
import br.com.soc.sst.domain.model.Colaborador;
import br.com.soc.sst.domain.model.StatusAso;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Caso de uso - GerenciarColaboradorUseCase (CRUD com inativação lógica)")
class GerenciarColaboradorServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-11-30T20:00:00Z"),
            ZoneOffset.UTC
    );
    private static final LocalDate HOJE = LocalDate.of(2026, 11, 30);

    @Mock
    private ColaboradorRepositoryPort colaboradorRepository;

    @Mock
    private ColaboradorAptidaoCachePort aptidaoCache;

    private GerenciarColaboradorUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new GerenciarColaboradorService(colaboradorRepository, aptidaoCache, FIXED_CLOCK);
    }

    @Test
    @DisplayName("Deve listar todos os colaboradores e suportar filtro por ativos")
    void deveListarTodosEFiltrarPorAtivos() {
        Colaborador ativoValido = new Colaborador(
                UUID.randomUUID(), "Ana Paula", "MAT-1001", "Técnica SST", HOJE.plusMonths(6), true
        );
        Colaborador ativoVencido = new Colaborador(
                UUID.randomUUID(), "Carlos Lima", "MAT-1002", "Operador", HOJE.minusDays(10), true
        );
        Colaborador inativo = new Colaborador(
                UUID.randomUUID(), "Mariana Costa", "MAT-1003", "Engenheira", HOJE.plusYears(1), false
        );

        when(colaboradorRepository.listarTodos()).thenReturn(List.of(ativoValido, ativoVencido, inativo));

        List<ColaboradorAptidao> todos = useCase.listarTodos(null);
        assertEquals(3, todos.size());
        assertEquals(StatusAso.VALIDO, todos.get(0).statusAso());
        assertTrue(todos.get(0).apto());
        assertEquals(StatusAso.VENCIDO, todos.get(1).statusAso());
        assertFalse(todos.get(1).apto());

        List<ColaboradorAptidao> somenteAtivos = useCase.listarTodos(true);
        assertEquals(2, somenteAtivos.size());
        assertTrue(somenteAtivos.stream().allMatch(item -> item.colaborador().isAtivo()));

        List<ColaboradorAptidao> somenteInativos = useCase.listarTodos(false);
        assertEquals(1, somenteInativos.size());
        assertEquals("MAT-1003", somenteInativos.get(0).colaborador().getMatricula());
    }

    @Test
    @DisplayName("Deve criar colaborador com matrícula normalizada, persistir e invalidar cache")
    void deveCriarColaboradorComSucesso() {
        when(colaboradorRepository.existePorMatricula("MAT-5001")).thenReturn(false);
        when(colaboradorRepository.salvar(any(Colaborador.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ColaboradorAptidao criado = useCase.criar(new CriarColaboradorCommand(
                "  mat-5001 ",
                "Roberto Silva",
                "Soldador",
                HOJE.plusMonths(12),
                true
        ));

        assertNotNull(criado.colaborador().getId());
        assertEquals("MAT-5001", criado.colaborador().getMatricula());
        assertEquals("Roberto Silva", criado.colaborador().getNome());
        assertEquals(StatusAso.VALIDO, criado.statusAso());
        assertTrue(criado.apto());

        verify(colaboradorRepository).salvar(any(Colaborador.class));
        verify(aptidaoCache).invalidar("MAT-5001");
    }

    @Test
    @DisplayName("Deve lançar ColaboradorJaExisteException quando matrícula já estiver cadastrada")
    void deveRejeitarMatriculaDuplicadaAoCriar() {
        when(colaboradorRepository.existePorMatricula("MAT-1001")).thenReturn(true);

        ColaboradorJaExisteException ex = assertThrows(
                ColaboradorJaExisteException.class,
                () -> useCase.criar(new CriarColaboradorCommand(
                        "mat-1001", "Duplicado", "Cargo", HOJE.plusDays(30), true
                ))
        );

        assertEquals("MAT-1001", ex.getMatricula());
        verify(colaboradorRepository, never()).salvar(any());
        verifyNoInteractions(aptidaoCache);
    }

    @Test
    @DisplayName("Deve atualizar dados, renovar ASO, atualizar status e invalidar cache Redis")
    void deveAtualizarColaboradorERenovarAso() {
        Colaborador existente = new Colaborador(
                UUID.randomUUID(), "Carlos Lima", "MAT-1002", "Operador Jr", HOJE.minusDays(20), true
        );
        when(colaboradorRepository.buscarPorMatricula("MAT-1002")).thenReturn(Optional.of(existente));
        when(colaboradorRepository.salvar(any(Colaborador.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ColaboradorAptidao atualizado = useCase.atualizar(new AtualizarColaboradorCommand(
                "mat-1002",
                "Carlos Eduardo Lima",
                "Operador Sênior",
                HOJE.plusMonths(10),
                true
        ));

        assertEquals("Carlos Eduardo Lima", atualizado.colaborador().getNome());
        assertEquals("Operador Sênior", atualizado.colaborador().getCargo());
        assertEquals(StatusAso.VALIDO, atualizado.statusAso());
        assertTrue(atualizado.apto());

        verify(colaboradorRepository).salvar(existente);
        verify(aptidaoCache).invalidar("MAT-1002");
    }

    @Test
    @DisplayName("Deve inativar logicamente o colaborador preservando registro e invalidando cache")
    void deveInativarColaboradorLogicamente() {
        Colaborador existente = new Colaborador(
                UUID.randomUUID(), "Ana Paula", "MAT-1001", "Técnica SST", HOJE.plusMonths(8), true
        );
        when(colaboradorRepository.buscarPorMatricula("MAT-1001")).thenReturn(Optional.of(existente));
        when(colaboradorRepository.salvar(any(Colaborador.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ColaboradorAptidao inativado = useCase.inativar("mat-1001");

        ArgumentCaptor<Colaborador> captor = ArgumentCaptor.forClass(Colaborador.class);
        verify(colaboradorRepository).salvar(captor.capture());

        assertFalse(captor.getValue().isAtivo());
        assertFalse(inativado.colaborador().isAtivo());
        assertFalse(inativado.apto());
        verify(aptidaoCache).invalidar("MAT-1001");
    }

    @Test
    @DisplayName("Deve reativar colaborador inativo, persistir no MySQL e invalidar cache")
    void deveReativarColaboradorInativo() {
        Colaborador inativo = new Colaborador(
                UUID.randomUUID(), "Mariana Costa", "MAT-1003", "Engenheira SST", HOJE.plusMonths(10), false
        );
        when(colaboradorRepository.buscarPorMatricula("MAT-1003")).thenReturn(Optional.of(inativo));
        when(colaboradorRepository.salvar(any(Colaborador.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ColaboradorAptidao reativado = useCase.reativar("mat-1003");

        ArgumentCaptor<Colaborador> captor = ArgumentCaptor.forClass(Colaborador.class);
        verify(colaboradorRepository).salvar(captor.capture());

        assertTrue(captor.getValue().isAtivo());
        assertTrue(reativado.colaborador().isAtivo());
        assertTrue(reativado.apto());
        verify(aptidaoCache).invalidar("MAT-1003");
    }

    @Test
    @DisplayName("Deve lançar ColaboradorNaoEncontradoException ao atualizar, inativar ou reativar matrícula inexistente")
    void deveLancarExcecaoParaMatriculaInexistente() {
        when(colaboradorRepository.buscarPorMatricula("MAT-9999")).thenReturn(Optional.empty());

        assertThrows(
                ColaboradorNaoEncontradoException.class,
                () -> useCase.atualizar(new AtualizarColaboradorCommand(
                        "MAT-9999", "Nome", "Cargo", HOJE.plusDays(10), true
                ))
        );
        assertThrows(
                ColaboradorNaoEncontradoException.class,
                () -> useCase.inativar("MAT-9999")
        );
        assertThrows(
                ColaboradorNaoEncontradoException.class,
                () -> useCase.reativar("MAT-9999")
        );

        verify(colaboradorRepository, never()).salvar(any());
        verifyNoInteractions(aptidaoCache);
    }
}
