package br.com.soc.sst.infrastructure.messaging.aws;

import br.com.soc.sst.application.port.out.EntregaEpiEventPublisherPort;
import br.com.soc.sst.domain.event.EntregaEpiRealizadaEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.SnsClientBuilder;
import software.amazon.awssdk.services.sns.model.MessageAttributeValue;
import software.amazon.awssdk.services.sns.model.PublishRequest;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.SqsClientBuilder;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Adaptador de mensageria assíncrona usando AWS SDK v2 para publicar notificações
 * de entrega de EPI em tópico SNS ou fila SQS, com fallback seguro para modo local
 * quando credenciais ou destino AWS não estiverem configurados.
 */
@ApplicationScoped
public class AwsEntregaEpiEventPublisherAdapter implements EntregaEpiEventPublisherPort {

    private static final Logger LOGGER = Logger.getLogger(AwsEntregaEpiEventPublisherAdapter.class.getName());

    enum ModoPublicacao {
        LOCAL,
        SNS,
        SQS
    }

    @Inject
    @ConfigProperty(name = "sst.aws.messaging.mode", defaultValue = "LOCAL")
    String modeConfig;

    @Inject
    @ConfigProperty(name = "sst.aws.region", defaultValue = "sa-east-1")
    String awsRegion;

    @Inject
    @ConfigProperty(name = "sst.aws.sns.topic-arn")
    Optional<String> snsTopicArn = Optional.empty();

    @Inject
    @ConfigProperty(name = "sst.aws.sqs.queue-url")
    Optional<String> sqsQueueUrl = Optional.empty();

    @Inject
    @ConfigProperty(name = "sst.aws.endpoint-override")
    Optional<String> endpointOverride = Optional.empty();

    private ModoPublicacao modoEfetivo = ModoPublicacao.LOCAL;
    private SnsClient snsClient;
    private SqsClient sqsClient;
    private final List<String> eventosPublicadosLocalmente = new CopyOnWriteArrayList<>();

    public AwsEntregaEpiEventPublisherAdapter() {
    }

    /**
     * Construtor auxiliar para testes unitários sem container CDI.
     */
    public AwsEntregaEpiEventPublisherAdapter(
            String modeConfig,
            String awsRegion,
            String snsTopicArn,
            String sqsQueueUrl,
            String endpointOverride
    ) {
        this.modeConfig = modeConfig;
        this.awsRegion = awsRegion;
        this.snsTopicArn = Optional.ofNullable(snsTopicArn).filter(s -> !s.isBlank());
        this.sqsQueueUrl = Optional.ofNullable(sqsQueueUrl).filter(s -> !s.isBlank());
        this.endpointOverride = Optional.ofNullable(endpointOverride).filter(s -> !s.isBlank());
        init();
    }

    @PostConstruct
    void init() {
        ModoPublicacao desejado = parseModo(modeConfig);
        if (desejado == ModoPublicacao.LOCAL) {
            this.modoEfetivo = ModoPublicacao.LOCAL;
            LOGGER.info("Publicador de eventos de EPI iniciado em modo LOCAL (fallback seguro).");
            return;
        }

        AwsCredentialsProvider credentialsProvider = resolverCredenciaisComFallback();
        if (credentialsProvider == null) {
            LOGGER.warning("Credenciais AWS ausentes; alternando publicador de eventos de EPI para modo LOCAL seguro.");
            this.modoEfetivo = ModoPublicacao.LOCAL;
            return;
        }

        Region region = Region.of(awsRegion != null && !awsRegion.isBlank() ? awsRegion.trim() : "sa-east-1");

        String endpoint = valorOpcional(endpointOverride);
        String topicArn = valorOpcional(snsTopicArn);
        String queueUrl = valorOpcional(sqsQueueUrl);

        if (desejado == ModoPublicacao.SNS) {
            if (isBlank(topicArn)) {
                LOGGER.warning("sst.aws.sns.topic-arn não configurado; alternando para modo LOCAL seguro.");
                this.modoEfetivo = ModoPublicacao.LOCAL;
                return;
            }
            SnsClientBuilder builder = SnsClient.builder()
                    .region(region)
                    .credentialsProvider(credentialsProvider)
                    .httpClientBuilder(UrlConnectionHttpClient.builder());
            if (!isBlank(endpoint)) {
                builder.endpointOverride(URI.create(endpoint));
            }
            this.snsClient = builder.build();
            this.modoEfetivo = ModoPublicacao.SNS;
            LOGGER.info(() -> "Publicador AWS SNS ativo para tópico: " + topicArn);
            return;
        }

        if (desejado == ModoPublicacao.SQS) {
            if (isBlank(queueUrl)) {
                LOGGER.warning("sst.aws.sqs.queue-url não configurado; alternando para modo LOCAL seguro.");
                this.modoEfetivo = ModoPublicacao.LOCAL;
                return;
            }
            SqsClientBuilder builder = SqsClient.builder()
                    .region(region)
                    .credentialsProvider(credentialsProvider)
                    .httpClientBuilder(UrlConnectionHttpClient.builder());
            if (!isBlank(endpoint)) {
                builder.endpointOverride(URI.create(endpoint));
            }
            this.sqsClient = builder.build();
            this.modoEfetivo = ModoPublicacao.SQS;
            LOGGER.info(() -> "Publicador AWS SQS ativo para fila: " + queueUrl);
        }
    }

    @PreDestroy
    void shutdown() {
        if (snsClient != null) {
            snsClient.close();
        }
        if (sqsClient != null) {
            sqsClient.close();
        }
    }

    @Override
    public void publicar(EntregaEpiRealizadaEvent evento) {
        String payload = EntregaEpiEventJsonSerializer.toJson(evento);

        switch (modoEfetivo) {
            case SNS -> publicarNoSns(evento, payload);
            case SQS -> publicarNoSqs(evento, payload);
            case LOCAL -> publicarLocalmente(payload);
        }
    }

    public ModoPublicacao getModoEfetivo() {
        return modoEfetivo;
    }

    public List<String> getEventosPublicadosLocalmente() {
        return List.copyOf(eventosPublicadosLocalmente);
    }

    private void publicarNoSns(EntregaEpiRealizadaEvent evento, String payload) {
        try {
            PublishRequest request = PublishRequest.builder()
                    .topicArn(valorOpcional(snsTopicArn))
                    .subject("Entrega de EPI realizada - " + evento.matriculaColaborador())
                    .message(payload)
                    .messageAttributes(Map.of(
                            "eventType", MessageAttributeValue.builder()
                                    .dataType("String")
                                    .stringValue("ENTREGA_EPI_REALIZADA")
                                    .build(),
                            "matriculaColaborador", MessageAttributeValue.builder()
                                    .dataType("String")
                                    .stringValue(evento.matriculaColaborador())
                                    .build()
                    ))
                    .build();
            var response = snsClient.publish(request);
            LOGGER.info(() -> "Evento de entrega de EPI publicado no SNS. messageId=" + response.messageId());
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Falha ao publicar evento no AWS SNS; registrando em fallback local.", e);
            publicarLocalmente(payload);
        }
    }

    private void publicarNoSqs(EntregaEpiRealizadaEvent evento, String payload) {
        try {
            SendMessageRequest request = SendMessageRequest.builder()
                    .queueUrl(valorOpcional(sqsQueueUrl))
                    .messageBody(payload)
                    .messageAttributes(Map.of(
                            "eventType", software.amazon.awssdk.services.sqs.model.MessageAttributeValue.builder()
                                    .dataType("String")
                                    .stringValue("ENTREGA_EPI_REALIZADA")
                                    .build(),
                            "matriculaColaborador", software.amazon.awssdk.services.sqs.model.MessageAttributeValue.builder()
                                    .dataType("String")
                                    .stringValue(evento.matriculaColaborador())
                                    .build()
                    ))
                    .build();
            var response = sqsClient.sendMessage(request);
            LOGGER.info(() -> "Evento de entrega de EPI publicado na fila SQS. messageId=" + response.messageId());
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Falha ao publicar evento no AWS SQS; registrando em fallback local.", e);
            publicarLocalmente(payload);
        }
    }

    private void publicarLocalmente(String payload) {
        eventosPublicadosLocalmente.add(payload);
        LOGGER.info(() -> "[LOCAL-EVENT-FALLBACK] Evento de entrega de EPI emitido: " + payload);
    }

    private AwsCredentialsProvider resolverCredenciaisComFallback() {
        DefaultCredentialsProvider defaultProvider = DefaultCredentialsProvider.create();
        try {
            defaultProvider.resolveCredentials();
            return defaultProvider;
        } catch (SdkClientException ex) {
            if (!isBlank(valorOpcional(endpointOverride))) {
                LOGGER.info("Endpoint customizado (ex.: LocalStack) detectado sem credenciais AWS; usando credenciais locais de teste.");
                return StaticCredentialsProvider.create(AwsBasicCredentials.create("test", "test"));
            }
            return null;
        }
    }

    private static String valorOpcional(Optional<String> optional) {
        if (optional == null || optional.isEmpty()) {
            return null;
        }
        String valor = optional.get().trim();
        return valor.isEmpty() ? null : valor;
    }

    private static ModoPublicacao parseModo(String valor) {
        if (isBlank(valor)) {
            return ModoPublicacao.LOCAL;
        }
        try {
            return ModoPublicacao.valueOf(valor.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return ModoPublicacao.LOCAL;
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
