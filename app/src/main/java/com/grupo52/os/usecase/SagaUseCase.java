package com.grupo52.os.usecase;

import com.grupo52.os.domain.Ordem;
import com.grupo52.os.domain.Saga;
import com.grupo52.os.domain.enums.TipoEventoSaga;
import com.grupo52.os.dto.comando.IniciarDiagnostico;
import com.grupo52.os.exception.NotFoundGatewayException;
import com.grupo52.os.gateway.SagaGateway;
import com.grupo52.os.messaging.Destino;
import com.grupo52.os.messaging.Outbox;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

// orquestrador da saga (docs/arquitetura/saga.md); comandos saem pela outbox na transação de quem chamou
@Service
@RequiredArgsConstructor
public class SagaUseCase {

    private final SagaGateway sagaGateway;
    private final Outbox outbox;
    private final ObjectMapper json;
    private final Clock clock;

    // passo 1: abre a saga junto com a OS e pede o diagnóstico
    @Transactional(propagation = Propagation.MANDATORY)
    public Saga iniciar(Ordem os) {
        LocalDateTime agora = LocalDateTime.now(clock);
        Saga saga = Saga.iniciar(os.getId(), MDC.get("correlationId"), agora);
        IniciarDiagnostico comando = IniciarDiagnostico.of(os);
        UUID messageId = outbox.registrar(Destino.EXECUTION, IniciarDiagnostico.TIPO, saga.getId().toString(),
                os.getId(), saga.getCorrelationId(), comando);
        saga.registrar(TipoEventoSaga.COMANDO, IniciarDiagnostico.TIPO, messageId, json.writeValueAsString(comando), agora);
        return sagaGateway.salvar(saga);
    }

    public Saga buscar(Long osId) throws NotFoundGatewayException {
        return sagaGateway.buscarPorOs(osId)
                .orElseThrow(() -> new NotFoundGatewayException("Saga da ordem de serviço não encontrada"));
    }
}
