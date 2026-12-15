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
            entry("NotaFiscalEmitida", Set.of(FIM)),
            // falhas: iniciam a compensação
            entry("OrcamentoRecusado", Set.of(GERAR_ORCAMENTO, APROVACAO)),
            entry("AquisicaoRecusada", Set.of(RESERVA, AQUISICAO)),
            entry("CobrancaFalhou", Set.of(COBRANCA)),
            entry("PagamentoRecusado", Set.of(COBRANCA, PAGAMENTO))
    );

    public static final String ENCERRAR_DIAGNOSTICO = "EncerrarDiagnostico";
    public static final String CANCELAR_ORCAMENTO = "CancelarOrcamento";
    public static final String LIBERAR_RESERVAS = "LiberarReservas";
    public static final String CANCELAR_COBRANCA = "CancelarCobranca";
    public static final String ESTORNAR_PAGAMENTO = "EstornarPagamento";
    public static final String CANCELAR_EXECUCAO = "CancelarExecucao";

    // respostas que confirmam cada compensação; CancelarCobranca vira estorno se o pagamento entrou antes
    private static final Map<String, Set<String>> CONFIRMACOES = Map.of(
            ENCERRAR_DIAGNOSTICO, Set.of("DiagnosticoEncerrado"),
            CANCELAR_ORCAMENTO, Set.of("OrcamentoCancelado"),
            LIBERAR_RESERVAS, Set.of("ReservasLiberadas"),
            CANCELAR_COBRANCA, Set.of("CobrancaCancelada", "PagamentoEstornado"),
            ESTORNAR_PAGAMENTO, Set.of("PagamentoEstornado"),
            CANCELAR_EXECUCAO, Set.of("ExecucaoCancelada")
    );

    private UUID id;
    private Long osId;
    private EstadoSaga estado;
    private PassoSaga passoAtual;
    private LocalDateTime prazo;
    private String compensacoesPendentes;
    private String motivo;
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
        aguardar(passo, null, agora);
    }

    // passo que espera o cliente ou compras; vencido o prazo, o agendador compensa
    public void aguardar(PassoSaga passo, LocalDateTime prazo, LocalDateTime agora) {
        passoAtual = passo;
        this.prazo = prazo;
        atualizadoEm = agora;
    }

    public String motivoDoPrazo() {
        return switch (passoAtual) {
            case APROVACAO -> "Prazo de aprovação vencido";
            case AQUISICAO -> "Prazo de aquisição vencido";
            case PAGAMENTO -> "Prazo de pagamento vencido";
            default -> "Prazo vencido";
        };
    }

    public void concluir(LocalDateTime agora) {
        estado = EstadoSaga.CONCLUIDA;
        avancar(FIM, agora);
    }

    // o que desfazer, em ordem inversa, conforme o último comando enviado (docs/arquitetura/saga.md)
    public List<String> compensacoes() {
        return switch (passoAtual) {
            case INICIAR_DIAGNOSTICO, DIAGNOSTICO -> List.of(ENCERRAR_DIAGNOSTICO);
            case GERAR_ORCAMENTO, APROVACAO -> List.of(CANCELAR_ORCAMENTO, ENCERRAR_DIAGNOSTICO);
            case RESERVA, AQUISICAO -> List.of(LIBERAR_RESERVAS, CANCELAR_ORCAMENTO, ENCERRAR_DIAGNOSTICO);
            case COBRANCA, PAGAMENTO -> List.of(CANCELAR_COBRANCA, LIBERAR_RESERVAS, CANCELAR_ORCAMENTO, ENCERRAR_DIAGNOSTICO);
            // depois do pagamento a execução cancelada já encerra o diagnóstico
            case LIBERACAO, INICIO_EXECUCAO, EXECUCAO -> List.of(CANCELAR_EXECUCAO, ESTORNAR_PAGAMENTO, LIBERAR_RESERVAS, CANCELAR_ORCAMENTO);
            case FIM -> List.of();
        };
    }

    public void esperarConfirmacaoAte(LocalDateTime prazo) {
        this.prazo = prazo;
    }

    public void falharCompensacao(LocalDateTime agora) {
        estado = EstadoSaga.FALHA_COMPENSACAO;
        prazo = null;
        atualizadoEm = agora;
    }

    public void compensar(List<String> lista, String motivo, LocalDateTime agora) {
        estado = EstadoSaga.COMPENSANDO;
        compensacoesPendentes = String.join(",", lista);
        this.motivo = motivo;
        atualizadoEm = agora;
    }

    public String compensacaoAtual() {
        return compensacoesPendentes == null || compensacoesPendentes.isBlank() ? null : compensacoesPendentes.split(",")[0];
    }

    // depois de FALHA_COMPENSACAO a confirmação ainda vale: o redrive da dlq continua de onde parou
    public boolean confirma(String tipo) {
        String atual = compensacaoAtual();
        boolean compensando = estado == EstadoSaga.COMPENSANDO || estado == EstadoSaga.FALHA_COMPENSACAO;
        return compensando && atual != null && CONFIRMACOES.get(atual).contains(tipo);
    }

    // tira a compensação confirmada da fila; sem mais nenhuma, a saga fica COMPENSADA
    public void confirmarCompensacao(LocalDateTime agora) {
        int virgula = compensacoesPendentes.indexOf(',');
        compensacoesPendentes = virgula < 0 ? null : compensacoesPendentes.substring(virgula + 1);
        estado = compensacoesPendentes == null ? EstadoSaga.COMPENSADA : EstadoSaga.COMPENSANDO;
        prazo = null;
        atualizadoEm = agora;
    }
}
