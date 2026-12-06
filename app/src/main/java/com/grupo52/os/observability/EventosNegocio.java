package com.grupo52.os.observability;

import com.grupo52.os.domain.enums.Status;
import com.newrelic.api.agent.NewRelic;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

// eventos customizados dos dashboards e alertas do new relic
public final class EventosNegocio {

    public static final String STATUS_ALTERADO = "OrdemStatusAlterado";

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
        NewRelic.getAgent().getInsights().recordCustomEvent(STATUS_ALTERADO, atributos);
        return atributos;
    }
}
