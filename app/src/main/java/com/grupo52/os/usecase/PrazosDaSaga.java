package com.grupo52.os.usecase;

import com.grupo52.os.observability.Rastreio;
import com.newrelic.api.agent.Trace;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

// a cada minuto, sagas com prazo vencido; lote pequeno para não segurar o lock
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.saga.verificar-prazos", havingValue = "true")
public class PrazosDaSaga {

    static final int LOTE = 20;

    private final SagaUseCase saga;
    private final Clock clock;

    @Scheduled(fixedDelayString = "${app.saga.intervalo-ms:60000}")
    @Trace(dispatcher = true)
    public void verificar() {
        try {
            saga.vencerPrazos(LocalDateTime.now(clock), LOTE);
        } finally {
            Rastreio.limpar();
        }
    }
}
