package com.grupo52.os.domain;

import com.grupo52.os.domain.enums.EstadoSaga;
import com.grupo52.os.domain.enums.PassoSaga;
import com.grupo52.os.domain.enums.TipoEventoSaga;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Saga {

    private UUID id;
    private Long osId;
    private EstadoSaga estado;
    private PassoSaga passoAtual;
    private LocalDateTime prazo;
    private String compensacoesPendentes;
    private String correlationId;
    private LocalDateTime criadoEm;
    private LocalDateTime atualizadoEm;
    private Long versao;

    @Builder.Default
    private List<SagaEvento> eventos = new ArrayList<>();

    public static Saga iniciar(Long osId, String correlationId, LocalDateTime agora) {
        return Saga.builder()
                .id(UUID.randomUUID())
                .osId(osId)
                .estado(EstadoSaga.EM_ANDAMENTO)
                .passoAtual(PassoSaga.INICIAR_DIAGNOSTICO)
                .correlationId(correlationId)
                .criadoEm(agora)
                .atualizadoEm(agora)
                .build();
    }

    // evento novo vai sem id; o gateway só insere esses
    public void registrar(TipoEventoSaga tipo, String mensagem, UUID messageId, String payload, LocalDateTime agora) {
        eventos.add(SagaEvento.builder().tipo(tipo).mensagem(mensagem).messageId(messageId)
                .payload(payload).ocorridoEm(agora).build());
        atualizadoEm = agora;
    }
}
