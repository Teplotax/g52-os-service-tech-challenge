package com.grupo52.os.messaging;

import com.grupo52.os.gateway.database.model.OutboxDatabase;
import com.grupo52.os.gateway.database.repository.OutboxRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlResponse;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageResponse;
import software.amazon.awssdk.services.sqs.model.SqsException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OutboxPublisherTest {

    private static final Instant AGORA = Instant.parse("2026-12-05T10:00:00Z");
    private static final LocalDateTime AGORA_LOCAL = LocalDateTime.ofInstant(AGORA, ZoneOffset.UTC);

    private final OutboxRepository repository = mock(OutboxRepository.class);
    private final SqsClient sqs = mock(SqsClient.class);
    private OutboxPublisher publisher;

    @BeforeEach
    void setUp() {
        FilasProperties filas = new FilasProperties("g52-os-saga-replies-dev", "g52-auth-clientes-dev", "", null);
        publisher = new OutboxPublisher(repository, sqs, filas, Clock.fixed(AGORA, ZoneOffset.UTC));
        ReflectionTestUtils.setField(publisher, "lote", 10);
        when(sqs.getQueueUrl(any(Consumer.class)))
                .thenReturn(GetQueueUrlResponse.builder().queueUrl("https://sqs/auth").build());
    }

    private static OutboxDatabase msg(String destino, String correlationId) {
        return OutboxDatabase.builder().id(UUID.randomUUID()).destino(destino).tipo("ClienteAtualizado")
                .correlationId(correlationId).sagaId(correlationId).trace(correlationId).corpo("{}").criadoEm(AGORA_LOCAL).proximaTentativa(AGORA_LOCAL).build();
    }

    @Test
    @SuppressWarnings("unchecked")
    void enviaEMarcaComoEnviadaGuardandoAUrl() {
        OutboxDatabase a = msg("auth", "c-1");
        OutboxDatabase b = msg("auth", null);
        when(repository.pendentes(any(), any())).thenReturn(List.of(a, b));
        when(sqs.sendMessage(any(Consumer.class))).thenAnswer(inv -> {
            SendMessageRequest.Builder req = SendMessageRequest.builder();
            ((Consumer<SendMessageRequest.Builder>) inv.getArgument(0)).accept(req);
            SendMessageRequest r = req.build();
            assertThat(r.queueUrl()).isEqualTo("https://sqs/auth");
            assertThat(r.messageAttributes()).containsKey("type");
            if (r.messageAttributes().containsKey("correlationId")) {
                assertThat(r.messageAttributes()).containsKeys("sagaId", "newrelic");
            }
            return SendMessageResponse.builder().build();
        });

        publisher.publicar();

        assertThat(a.getEnviadoEm()).isEqualTo(AGORA_LOCAL);
        assertThat(b.getEnviadoEm()).isEqualTo(AGORA_LOCAL);
        verify(sqs, times(1)).getQueueUrl(any(Consumer.class));
        verify(sqs, times(2)).sendMessage(any(Consumer.class));
    }

    @Test
    void filaNaoConfiguradaContaComoFalha() {
        OutboxDatabase billing = msg("billing", null);
        OutboxDatabase execution = msg("execution", null);
        OutboxDatabase outro = msg("xpto", null);
        when(repository.pendentes(any(), any())).thenReturn(List.of(billing, execution, outro));

        publisher.publicar();

        for (OutboxDatabase m : List.of(billing, execution, outro)) {
            assertThat(m.getEnviadoEm()).isNull();
            assertThat(m.getTentativas()).isEqualTo(1);
            assertThat(m.getProximaTentativa()).isEqualTo(AGORA_LOCAL.plusSeconds(2));
            assertThat(m.getUltimoErro()).contains("fila não configurada");
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void erroDoSqsReagenda() {
        OutboxDatabase m = msg("auth", null);
        when(repository.pendentes(any(), any())).thenReturn(List.of(m));
        when(sqs.sendMessage(any(Consumer.class))).thenThrow(SqsException.builder().message("fora").build());

        publisher.publicar();

        assertThat(m.getTentativas()).isEqualTo(1);
        assertThat(m.getUltimoErro()).startsWith("SqsException");
    }

    @Test
    void esperaDobraAteCincoMinutosETruncaOErro() {
        OutboxDatabase m = msg("auth", null);
        for (int i = 0; i < 30; i++) m.falhou("x".repeat(2000), AGORA_LOCAL);
        assertThat(m.getProximaTentativa()).isEqualTo(AGORA_LOCAL.plusSeconds(300));
        assertThat(m.getUltimoErro()).hasSize(1000);

        m.falhou(null, AGORA_LOCAL);
        assertThat(m.getUltimoErro()).isNull();
        m.enviada(AGORA_LOCAL);
        assertThat(m.getEnviadoEm()).isEqualTo(AGORA_LOCAL);
    }

    @Test
    void destinos() {
        assertThat(Destino.AUTH.chave()).isEqualTo("auth");
        FilasProperties f = new FilasProperties("e", "a", "b", "x");
        assertThat(f.nome("auth")).isEqualTo("a");
        assertThat(f.nome("billing")).isEqualTo("b");
        assertThat(f.nome("execution")).isEqualTo("x");
        assertThat(f.nome("outro")).isNull();
    }
}
