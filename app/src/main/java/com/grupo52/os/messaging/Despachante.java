package com.grupo52.os.messaging;

import com.grupo52.os.usecase.SagaUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

// lê o envelope e entrega para o orquestrador; exceção faz a mensagem voltar para a fila
@Slf4j
@Component
@RequiredArgsConstructor
public class Despachante {

    private final SagaUseCase saga;
    private final ObjectMapper json;

    public void processar(String corpo) {
        // decimais como BigDecimal: valores e serviços seguem para o billing sem passar por double
        JsonNode raiz = json.reader().with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).readTree(corpo);
        Resposta r = new Resposta(texto(raiz, "messageId"), texto(raiz, "type"), texto(raiz, "sagaId"),
                raiz.hasNonNull("osId") ? raiz.get("osId").asLong() : null, texto(raiz, "correlationId"), raiz.get("payload"));
        if (r.messageId() == null || r.type() == null || r.osId() == null) {
            log.error("mensagem sem messageId, type ou osId descartada: {}", corpo);
            return;
        }
        if (r.correlationId() != null) MDC.put("correlationId", r.correlationId());
        try {
            saga.responder(r);
        } finally {
            MDC.remove("correlationId");
        }
    }

    private static String texto(JsonNode raiz, String campo) {
        return raiz.hasNonNull(campo) ? raiz.get(campo).asString() : null;
    }
}
