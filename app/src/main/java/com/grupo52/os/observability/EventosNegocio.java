package com.grupo52.os.observability;

import com.grupo52.os.domain.Saga;
import com.grupo52.os.domain.enums.EstadoSaga;
import com.grupo52.os.domain.enums.PassoSaga;
import com.grupo52.os.domain.enums.Status;
import com.newrelic.api.agent.NewRelic;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

// eventos customizados dos dashboards e alertas do new relic
public final class EventosNegocio {

    public static final String STATUS_ALTERADO = "OrdemStatusAlterado";
    public static final String SAGA_AVANCOU = "SagaAvancou";
    public static final String MENSAGEM_FALHOU = "MensagemFalhou";
    public static final String FILA_DLQ = "FilaDlq";

    private EventosNegocio() {}

    // tempoNoStatusAnterior é null na abertura da OS
    public static Map<String, Object> statusAlterado(Long osId, Status status, Status anterior, Duration tempoNoStatusAnterior) {
        Map<String, Object> atributos = new HashMap<>();
        atributos.put("osId", osId);
        atributos.put("status", status.name());
        if (anterior != null) {
            atributos.put("statusAnterior", anterior.name());
        }
        if (tempoNoStatusAnterior != null) {
            atributos.put("segundosNoStatusAnterior", tempoNoStatusAnterior.toMillis() / 1000.0);
        }
        return enviar(STATUS_ALTERADO, atributos);
    }

    // como a saga estava antes de uma resposta, cancelamento ou prazo vencido
    public record Antes(PassoSaga passo, EstadoSaga estado, LocalDateTime desde) {

        public static Antes de(Saga saga) {
            return new Antes(saga.getPassoAtual(), saga.getEstado(), saga.getAtualizadoEm());
        }
    }

    // funil, compensações e tempo por passo; antes é null na abertura
    public static Map<String, Object> sagaAvancou(Saga saga, String causa, Antes antes) {
        Map<String, Object> atributos = new HashMap<>();
        atributos.put("sagaId", saga.getId().toString());
        atributos.put("osId", saga.getOsId());
        atributos.put("causa", causa);
        atributos.put("passo", saga.getPassoAtual().name());
        atributos.put("estado", saga.getEstado().name());
        if (saga.getMotivo() != null) atributos.put("motivo", saga.getMotivo());
        if (antes != null) {
            atributos.put("passoAnterior", antes.passo().name());
            atributos.put("estadoAnterior", antes.estado().name());
            atributos.put("segundosNoPasso", Duration.between(antes.desde(), saga.getAtualizadoEm()).toMillis() / 1000.0);
        }
        return enviar(SAGA_AVANCOU, atributos);
    }

    // na última tentativa (maxReceiveCount da fila) a mensagem vai para a dlq
    public static Map<String, Object> mensagemFalhou(String tipo, String sagaId, int tentativa, Exception e) {
        Map<String, Object> atributos = new HashMap<>();
        atributos.put("tipo", tipo);
        atributos.put("tentativa", tentativa);
        atributos.put("erro", e.getClass().getSimpleName());
        if (sagaId != null) atributos.put("sagaId", sagaId);
        return enviar(MENSAGEM_FALHOU, atributos);
    }

    public static Map<String, Object> dlq(String fila, int mensagens) {
        Map<String, Object> atributos = new HashMap<>();
        atributos.put("fila", fila);
        atributos.put("mensagens", mensagens);
        return enviar(FILA_DLQ, atributos);
    }

    private static Map<String, Object> enviar(String tipo, Map<String, Object> atributos) {
        NewRelic.getAgent().getInsights().recordCustomEvent(tipo, atributos);
        return atributos;
    }
}
