package com.grupo52.os.observability;

import com.grupo52.os.domain.Saga;
import com.grupo52.os.domain.enums.PassoSaga;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EventosNegocioTest {

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 30, 10, 0);

    @Test
    void avancoDaSagaTemOTempoNoPasso() {
        Saga saga = Saga.iniciar(1L, "c-1", INICIO);
        assertThat(EventosNegocio.sagaAvancou(saga, "Abertura", null))
                .containsEntry("passo", "INICIAR_DIAGNOSTICO").containsEntry("estado", "EM_ANDAMENTO")
                .doesNotContainKeys("passoAnterior", "segundosNoPasso", "motivo");

        EventosNegocio.Antes antes = EventosNegocio.Antes.de(saga);
        saga.avancar(PassoSaga.DIAGNOSTICO, INICIO.plusSeconds(90));
        assertThat(EventosNegocio.sagaAvancou(saga, "DiagnosticoIniciado", antes))
                .containsEntry("passoAnterior", "INICIAR_DIAGNOSTICO").containsEntry("passo", "DIAGNOSTICO")
                .containsEntry("segundosNoPasso", 90.0);
    }

    @Test
    void compensacaoLevaOMotivo() {
        Saga saga = Saga.iniciar(1L, null, INICIO);
        EventosNegocio.Antes antes = EventosNegocio.Antes.de(saga);
        saga.compensar(List.of(Saga.ENCERRAR_DIAGNOSTICO), "Cancelada pela equipe", INICIO);
        assertThat(EventosNegocio.sagaAvancou(saga, "Cancelamento", antes))
                .containsEntry("estadoAnterior", "EM_ANDAMENTO").containsEntry("estado", "COMPENSANDO")
                .containsEntry("motivo", "Cancelada pela equipe");
    }

    @Test
    void mensagemQueFalhou() {
        assertThat(EventosNegocio.mensagemFalhou("ItensReservados", "s-1", 5, new IllegalStateException("x")))
                .containsEntry("tipo", "ItensReservados").containsEntry("sagaId", "s-1")
                .containsEntry("tentativa", 5).containsEntry("erro", "IllegalStateException");
        assertThat(EventosNegocio.mensagemFalhou("X", null, 1, new RuntimeException())).doesNotContainKey("sagaId");
    }
}
