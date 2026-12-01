package br.com.soc.sst.application.service;

import br.com.soc.sst.application.port.in.ConsultarColaboradorUseCase;
import br.com.soc.sst.application.port.in.ConsultarColaboradorUseCase.ColaboradorAptidao;
import br.com.soc.sst.application.port.in.RegistrarEntregaEpiUseCase;
import br.com.soc.sst.application.port.out.EntregaEpiEventPublisherPort;
import br.com.soc.sst.application.port.out.EntregaEpiRepositoryPort;
import br.com.soc.sst.application.port.out.EpiRepositoryPort;
import br.com.soc.sst.domain.event.EntregaEpiRealizadaEvent;
import br.com.soc.sst.domain.exception.EpiNaoEncontradoException;
import br.com.soc.sst.domain.model.Colaborador;
import br.com.soc.sst.domain.model.EntregaEpi;
import br.com.soc.sst.domain.model.Epi;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Serviço de aplicação puro responsável por orquestrar o registro de entrega de EPI:
 * consulta o colaborador, valida se o ASO está VÁLIDO (lançando AsoVencidoException se vencido),
 * valida a disponibilidade do EPI, persiste a entrega e publica o evento de integração.
 */
public class RegistrarEntregaEpiService implements RegistrarEntregaEpiUseCase {

    private final ConsultarColaboradorUseCase consultarColaboradorUseCase;
    private final EpiRepositoryPort epiRepository;
    private final EntregaEpiRepositoryPort entregaEpiRepository;
    private final EntregaEpiEventPublisherPort eventPublisher;
    private final Clock clock;

    public RegistrarEntregaEpiService(
            ConsultarColaboradorUseCase consultarColaboradorUseCase,
            EpiRepositoryPort epiRepository,
            EntregaEpiRepositoryPort entregaEpiRepository,
            EntregaEpiEventPublisherPort eventPublisher,
            Clock clock
    ) {
        this.consultarColaboradorUseCase = Objects.requireNonNull(
                consultarColaboradorUseCase,
                "ConsultarColaboradorUseCase é obrigatório"
        );
        this.epiRepository = Objects.requireNonNull(epiRepository, "EpiRepositoryPort é obrigatório");
        this.entregaEpiRepository = Objects.requireNonNull(
                entregaEpiRepository,
                "EntregaEpiRepositoryPort é obrigatório"
        );
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "EntregaEpiEventPublisherPort é obrigatório");
        this.clock = Objects.requireNonNull(clock, "Clock é obrigatório");
    }

    @Override
    public EntregaEpiResultado registrar(RegistrarEntregaEpiCommand command) {
        if (command == null) {
            throw new IllegalArgumentException("Os dados para registro de entrega de EPI são obrigatórios.");
        }
        if (command.matriculaColaborador() == null || command.matriculaColaborador().isBlank()) {
            throw new IllegalArgumentException("A matrícula do colaborador é obrigatória.");
        }
        if (command.epiId() == null) {
            throw new IllegalArgumentException("O identificador do EPI (epiId) é obrigatório.");
        }

        // 1. Consulta colaborador (com suporte a cache) e exige aptidão / ASO válido
        ColaboradorAptidao aptidao = consultarColaboradorUseCase.consultarVerificandoAptidao(
                command.matriculaColaborador().trim()
        );
        Colaborador colaborador = aptidao.colaborador();

        // 2. Consulta e valida disponibilidade do EPI
        Epi epi = epiRepository.buscarPorId(command.epiId())
                .orElseThrow(() -> new EpiNaoEncontradoException(command.epiId()));
        epi.verificarDisponibilidade();

        // 3. Registra e persiste a entrega
        LocalDateTime agoraLocal = LocalDateTime.now(clock);
        EntregaEpi entrega = EntregaEpi.registrar(colaborador.getMatricula(), epi.getId(), agoraLocal);
        EntregaEpi entregaSalva = entregaEpiRepository.salvar(entrega);

        // 4. Publica evento de domínio / integração
        EntregaEpiRealizadaEvent evento = new EntregaEpiRealizadaEvent(
                UUID.randomUUID(),
                entregaSalva.getId(),
                colaborador.getMatricula(),
                colaborador.getNome(),
                epi.getId(),
                epi.getCodigo(),
                epi.getCa(),
                entregaSalva.getDataEntrega(),
                entregaSalva.getStatus(),
                Instant.now(clock)
        );
        eventPublisher.publicar(evento);

        return new EntregaEpiResultado(entregaSalva, epi, colaborador.getNome());
    }
}
