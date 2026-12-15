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
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.grupo52.os.domain.enums.PassoSaga.*;
import static java.util.Map.entry;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Saga {

    // passos em que cada resposta vale; algumas valem também um passo antes, porque a fila não garante ordem
    private static final Map<String, Set<PassoSaga>> ESPERADAS = Map.ofEntries(
            entry("DiagnosticoIniciado", Set.of(INICIAR_DIAGNOSTICO)),
            entry("DiagnosticoConcluido", Set.of(INICIAR_DIAGNOSTICO, DIAGNOSTICO)),
            entry("OrcamentoGerado", Set.of(GERAR_ORCAMENTO)),
            entry("OrcamentoAprovado", Set.of(GERAR_ORCAMENTO, APROVACAO)),
            entry("AquisicaoNecessaria", Set.of(RESERVA)),
            entry("ItensReservados", Set.of(RESERVA, AQUISICAO)),
            entry("CobrancaCriada", Set.of(COBRANCA)),
            entry("PagamentoConfirmado", Set.of(COBRANCA, PAGAMENTO)),
            entry("ExecucaoEnfileirada", Set.of(LIBERACAO)),
            entry("ExecucaoIniciada", Set.of(LIBERACAO, INICIO_EXECUCAO)),
            entry("ExecucaoFinalizada", Set.of(INICIO_EXECUCAO, EXECUCAO)),
            entry("NotaFiscalEmitida", Set.of(FIM))
    );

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

    public boolean aceita(String tipo) {
        Set<PassoSaga> passos = ESPERADAS.get(tipo);
        boolean ativa = estado == EstadoSaga.EM_ANDAMENTO || estado == EstadoSaga.CONCLUIDA;
        return ativa && passos != null && passos.contains(passoAtual);
    }

    public void avancar(PassoSaga passo, LocalDateTime agora) {
        passoAtual = passo;
        atualizadoEm = agora;
    }

    public void concluir(LocalDateTime agora) {
        estado = EstadoSaga.CONCLUIDA;
        avancar(FIM, agora);
    }
}
