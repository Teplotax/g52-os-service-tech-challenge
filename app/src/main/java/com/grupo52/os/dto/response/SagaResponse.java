package com.grupo52.os.dto.response;

import com.fasterxml.jackson.annotation.JsonRawValue;
import com.grupo52.os.domain.Saga;
import com.grupo52.os.domain.SagaEvento;
import com.grupo52.os.domain.enums.EstadoSaga;
import com.grupo52.os.domain.enums.PassoSaga;
import com.grupo52.os.domain.enums.TipoEventoSaga;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record SagaResponse(UUID id, Long osId, EstadoSaga estado, PassoSaga passoAtual, LocalDateTime prazo,
                           List<String> compensacoesPendentes, String motivo, LocalDateTime criadoEm, LocalDateTime atualizadoEm,
                           List<Evento> eventos) {

    // payload já é json, sai como objeto
    public record Evento(TipoEventoSaga tipo, String mensagem, UUID messageId, @JsonRawValue String payload,
                         LocalDateTime ocorridoEm) {
        static Evento of(SagaEvento e) {
            return new Evento(e.getTipo(), e.getMensagem(), e.getMessageId(), e.getPayload(), e.getOcorridoEm());
        }
    }

    public static SagaResponse of(Saga s) {
        List<String> pendentes = s.getCompensacoesPendentes() == null || s.getCompensacoesPendentes().isBlank()
                ? List.of() : List.of(s.getCompensacoesPendentes().split(","));
        return new SagaResponse(s.getId(), s.getOsId(), s.getEstado(), s.getPassoAtual(), s.getPrazo(), pendentes, s.getMotivo(),
                s.getCriadoEm(), s.getAtualizadoEm(), s.getEventos().stream().map(Evento::of).toList());
    }
}
