package com.grupo52.os.messaging;

import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;

// envelope de uma resposta do Billing ou do Execution
public record Resposta(String messageId, String type, String sagaId, Long osId, String correlationId, JsonNode payload) {

    public JsonNode campo(String nome) {
        JsonNode v = payload == null ? null : payload.get(nome);
        return v == null || v.isNull() ? null : v;
    }

    public BigDecimal decimal(String nome) {
        JsonNode v = campo(nome);
        return v == null ? null : v.decimalValue();
    }
}
