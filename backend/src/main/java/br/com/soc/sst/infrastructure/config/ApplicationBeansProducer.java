package br.com.soc.sst.infrastructure.config;

import br.com.soc.sst.application.port.in.AutenticarUsuarioUseCase;
import br.com.soc.sst.application.port.in.ConsultarColaboradorUseCase;
import br.com.soc.sst.application.port.in.ConsultarEntregasEpiUseCase;
import br.com.soc.sst.application.port.in.GerenciarColaboradorUseCase;
import br.com.soc.sst.application.port.in.GerenciarEpiUseCase;
import br.com.soc.sst.application.port.in.RegistrarEntregaEpiUseCase;
import br.com.soc.sst.application.port.out.ColaboradorAptidaoCachePort;
import br.com.soc.sst.application.port.out.ColaboradorRepositoryPort;
import br.com.soc.sst.application.port.out.EntregaEpiEventPublisherPort;
import br.com.soc.sst.application.port.out.EntregaEpiRepositoryPort;
import br.com.soc.sst.application.port.out.EpiRepositoryPort;
import br.com.soc.sst.application.port.out.IdentityProviderPort;
import br.com.soc.sst.application.port.out.TokenProviderPort;
import br.com.soc.sst.application.service.AutenticarUsuarioService;
import br.com.soc.sst.application.service.ConsultarColaboradorService;
import br.com.soc.sst.application.service.ConsultarEntregasEpiService;
import br.com.soc.sst.application.service.GerenciarColaboradorService;
import br.com.soc.sst.application.service.GerenciarEpiService;
import br.com.soc.sst.application.service.RegistrarEntregaEpiService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

import java.time.Clock;

/**
 * Configuração CDI responsável por ligar os adaptadores de infraestrutura às
 * portas e serviços de aplicação, mantendo domínio e casos de uso 100% livres
 * de anotações de framework.
 */
@ApplicationScoped
public class ApplicationBeansProducer {

    @Produces
    @ApplicationScoped
    public Clock systemClock() {
        return Clock.systemDefaultZone();
    }

    @Produces
    @ApplicationScoped
    public AutenticarUsuarioUseCase autenticarUsuarioUseCase(
            IdentityProviderPort identityProviderPort,
            TokenProviderPort tokenProviderPort
    ) {
        return new AutenticarUsuarioService(identityProviderPort, tokenProviderPort);
    }

    @Produces
    @ApplicationScoped
    public ConsultarColaboradorUseCase consultarColaboradorUseCase(
            ColaboradorRepositoryPort colaboradorRepositoryPort,
            ColaboradorAptidaoCachePort colaboradorAptidaoCachePort,
            Clock clock
    ) {
        return new ConsultarColaboradorService(colaboradorRepositoryPort, colaboradorAptidaoCachePort, clock);
    }

    @Produces
    @ApplicationScoped
    public GerenciarColaboradorUseCase gerenciarColaboradorUseCase(
            ColaboradorRepositoryPort colaboradorRepositoryPort,
            ColaboradorAptidaoCachePort colaboradorAptidaoCachePort,
            Clock clock
    ) {
        return new GerenciarColaboradorService(colaboradorRepositoryPort, colaboradorAptidaoCachePort, clock);
    }

    @Produces
    @ApplicationScoped
    public GerenciarEpiUseCase gerenciarEpiUseCase(EpiRepositoryPort epiRepositoryPort) {
        return new GerenciarEpiService(epiRepositoryPort);
    }

    @Produces
    @ApplicationScoped
    public RegistrarEntregaEpiUseCase registrarEntregaEpiUseCase(
            ConsultarColaboradorUseCase consultarColaboradorUseCase,
            EpiRepositoryPort epiRepositoryPort,
            EntregaEpiRepositoryPort entregaEpiRepositoryPort,
            EntregaEpiEventPublisherPort entregaEpiEventPublisherPort,
            Clock clock
    ) {
        return new RegistrarEntregaEpiService(
                consultarColaboradorUseCase,
                epiRepositoryPort,
                entregaEpiRepositoryPort,
                entregaEpiEventPublisherPort,
                clock
        );
    }

    @Produces
    @ApplicationScoped
    public ConsultarEntregasEpiUseCase consultarEntregasEpiUseCase(
            ColaboradorRepositoryPort colaboradorRepositoryPort,
            EntregaEpiRepositoryPort entregaEpiRepositoryPort
    ) {
        return new ConsultarEntregasEpiService(colaboradorRepositoryPort, entregaEpiRepositoryPort);
    }
}
