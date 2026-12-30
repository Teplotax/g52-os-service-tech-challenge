package com.grupo52.os.messaging;

import com.grupo52.os.gateway.database.model.OutboxDatabase;
import com.grupo52.os.gateway.database.repository.OutboxRepository;
import com.grupo52.os.observability.Rastreio;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

// grava junto com a transação de quem chamou; o OutboxPublisher manda depois
@Component
@RequiredArgsConstructor
public class Outbox {

    private final OutboxRepository repository;
    private final ObjectMapper mapper;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public UUID registrar(Destino destino, String tipo, Long osId, Object payload) {
        return registrar(destino, tipo, null, osId, MDC.get("correlationId"), payload);
    }

    // comandos da saga levam o sagaId e o correlationId de quem abriu a OS; devolve o messageId
    @Transactional(propagation = Propagation.MANDATORY)
    public UUID registrar(Destino destino, String tipo, String sagaId, Long osId, String correlationId, Object payload) {
        Rastreio.marcar(null, sagaId, osId);
        UUID id = UUID.randomUUID();
        Envelope envelope = new Envelope(id, tipo, sagaId, osId, correlationId, clock.instant(), Envelope.PRODUCER, payload);
        LocalDateTime agora = LocalDateTime.now(clock);
        repository.save(OutboxDatabase.builder()
                .id(id)
                .destino(destino.chave())
                .tipo(tipo)
                .correlationId(correlationId)
                .sagaId(sagaId)
                .trace(Rastreio.trace())
                .corpo(mapper.writeValueAsString(envelope))
                .criadoEm(agora)
                .proximaTentativa(agora)
                .build());
        return id;
    }
}
