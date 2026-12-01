package br.com.soc.sst.application.service;

import br.com.soc.sst.application.port.in.GerenciarEpiUseCase;
import br.com.soc.sst.application.port.in.GerenciarEpiUseCase.AtualizarEpiCommand;
import br.com.soc.sst.application.port.in.GerenciarEpiUseCase.CriarEpiCommand;
import br.com.soc.sst.application.port.out.EpiRepositoryPort;
import br.com.soc.sst.domain.exception.EpiJaExisteException;
import br.com.soc.sst.domain.exception.EpiNaoEncontradoException;
import br.com.soc.sst.domain.model.Epi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Caso de uso - GerenciarEpiUseCase (CRUD com inativação/reativação lógica)")
class GerenciarEpiServiceTest {

    @Mock
    private EpiRepositoryPort epiRepository;

    private GerenciarEpiUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new GerenciarEpiService(epiRepository);
    }

    @Test
    @DisplayName("Deve listar todos os EPIs e filtrar por ativos/inativos")
    void deveListarEpisComFiltroDeAtivos() {
        Epi ativo = new Epi(UUID.randomUUID(), "EPI-CAP-01", "Capacete Classe B", "CA-31469", true);
        Epi inativo = new Epi(UUID.randomUUID(), "EPI-OCU-99", "Óculos Antigo", "CA-10294", false);

        when(epiRepository.listarTodos()).thenReturn(List.of(ativo, inativo));

        assertEquals(2, useCase.listarTodos(null).size());
        assertEquals(1, useCase.listarTodos(true).size());
        assertEquals("EPI-CAP-01", useCase.listarTodos(true).get(0).getCodigo());
        assertEquals(1, useCase.listarTodos(false).size());
        assertEquals("EPI-OCU-99", useCase.listarTodos(false).get(0).getCodigo());
    }

    @Test
    @DisplayName("Deve criar novo EPI normalizando código e CA")
    void deveCriarEpiComSucesso() {
        when(epiRepository.existePorCodigo("EPI-BOT-01")).thenReturn(false);
        when(epiRepository.salvar(any(Epi.class))).thenAnswer(inv -> inv.getArgument(0));

        Epi criado = useCase.criar(new CriarEpiCommand(
                "  epi-bot-01 ",
                "Botina de Segurança com Biqueira",
                "  ca-41200 ",
                true
        ));

        assertNotNull(criado.getId());
        assertEquals("EPI-BOT-01", criado.getCodigo());
        assertEquals("CA-41200", criado.getCa());
        assertTrue(criado.isAtivo());
        verify(epiRepository).salvar(any(Epi.class));
    }

    @Test
    @DisplayName("Deve lançar EpiJaExisteException ao tentar cadastrar código duplicado")
    void deveRejeitarCodigoDuplicado() {
        when(epiRepository.existePorCodigo("EPI-CAP-01")).thenReturn(true);

        EpiJaExisteException ex = assertThrows(
                EpiJaExisteException.class,
                () -> useCase.criar(new CriarEpiCommand("epi-cap-01", "Outro", "CA-99999", true))
        );

        assertEquals("EPI-CAP-01", ex.getCodigo());
        verify(epiRepository, never()).salvar(any());
    }

    @Test
    @DisplayName("Deve atualizar descrição e CA preservando o status ativo atual")
    void deveAtualizarDescricaoECaSemAlterarStatus() {
        UUID id = UUID.randomUUID();
        Epi existente = new Epi(id, "EPI-CAP-01", "Capacete Antigo", "CA-11111", true);

        when(epiRepository.buscarPorId(id)).thenReturn(Optional.of(existente));
        when(epiRepository.salvar(any(Epi.class))).thenAnswer(inv -> inv.getArgument(0));

        Epi atualizado = useCase.atualizar(new AtualizarEpiCommand(id, "Capacete Classe B Novo", "ca-31469"));

        assertEquals("Capacete Classe B Novo", atualizado.getDescricao());
        assertEquals("CA-31469", atualizado.getCa());
        assertTrue(atualizado.isAtivo());
        verify(epiRepository).salvar(existente);
    }

    @Test
    @DisplayName("Deve inativar logicamente e reativar EPI preservando registro no banco")
    void deveInativarEReativarEpi() {
        UUID id = UUID.randomUUID();
        Epi existente = new Epi(id, "EPI-LUV-10", "Luva NR-10", "CA-28102", true);

        when(epiRepository.buscarPorId(id)).thenReturn(Optional.of(existente));
        when(epiRepository.salvar(any(Epi.class))).thenAnswer(inv -> inv.getArgument(0));

        Epi inativado = useCase.inativar(id);
        assertFalse(inativado.isAtivo());

        Epi reativado = useCase.reativar(id);
        assertTrue(reativado.isAtivo());

        ArgumentCaptor<Epi> captor = ArgumentCaptor.forClass(Epi.class);
        verify(epiRepository, org.mockito.Mockito.times(2)).salvar(captor.capture());
    }

    @Test
    @DisplayName("Deve lançar EpiNaoEncontradoException para identificador inexistente")
    void deveLancarExcecaoParaEpiInexistente() {
        UUID desconhecido = UUID.randomUUID();
        when(epiRepository.buscarPorId(desconhecido)).thenReturn(Optional.empty());

        assertThrows(EpiNaoEncontradoException.class, () -> useCase.buscarPorId(desconhecido));
        assertThrows(EpiNaoEncontradoException.class, () -> useCase.inativar(desconhecido));
        assertThrows(EpiNaoEncontradoException.class, () -> useCase.reativar(desconhecido));
        verify(epiRepository, never()).salvar(any());
    }
}
