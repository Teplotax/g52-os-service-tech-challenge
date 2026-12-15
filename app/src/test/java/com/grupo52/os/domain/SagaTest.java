package com.grupo52.os.domain;

import com.grupo52.os.domain.enums.EstadoSaga;
import com.grupo52.os.domain.enums.PassoSaga;
import com.grupo52.os.domain.enums.TipoEventoSaga;
import com.grupo52.os.dto.response.SagaResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SagaTest {

    private final LocalDateTime agora = LocalDateTime.of(2026, 12, 14, 10, 0);

    @Test
    void iniciaEsperandoODiagnostico() {
        Saga saga = Saga.iniciar(7L, "req-1", agora);
        assertThat(saga.getId()).isNotNull();
        assertThat(saga.getEstado()).isEqualTo(EstadoSaga.EM_ANDAMENTO);
        assertThat(saga.getPassoAtual()).isEqualTo(PassoSaga.INICIAR_DIAGNOSTICO);
        assertThat(saga.getCorrelationId()).isEqualTo("req-1");
        assertThat(saga.getEventos()).isEmpty();
    }

    @Test
    void registrarGuardaOEventoEAtualizaAData() {
        Saga saga = Saga.iniciar(7L, null, agora);
        UUID messageId = UUID.randomUUID();
        saga.registrar(TipoEventoSaga.COMANDO, "IniciarDiagnostico", messageId, "{}", agora.plusMinutes(1));
        assertThat(saga.getEventos()).singleElement()
                .satisfies(e -> {
                    assertThat(e.getId()).isNull();
                    assertThat(e.getMessageId()).isEqualTo(messageId);
                });
        assertThat(saga.getAtualizadoEm()).isEqualTo(agora.plusMinutes(1));
    }

    @Test
    void respostaSeparaAsCompensacoesPendentes() {
        Saga vazia = Saga.iniciar(7L, null, agora);
        assertThat(SagaResponse.of(vazia).compensacoesPendentes()).isEmpty();

        Saga comPendentes = Saga.builder().id(UUID.randomUUID()).osId(7L)
                .compensacoesPendentes("CancelarCobranca,LiberarPecas").build();
        assertThat(SagaResponse.of(comPendentes).compensacoesPendentes())
                .containsExactly("CancelarCobranca", "LiberarPecas");
    }
}
