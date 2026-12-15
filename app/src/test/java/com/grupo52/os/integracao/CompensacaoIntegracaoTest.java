package com.grupo52.os.integracao;

import com.grupo52.os.domain.enums.EstadoSaga;
import com.grupo52.os.gateway.database.model.OutboxDatabase;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CompensacaoIntegracaoTest extends SagaIntegracaoBase {

    private static final List<String> COMPENSACOES = List.of("EncerrarDiagnostico", "CancelarOrcamento",
            "LiberarReservas", "CancelarCobranca", "EstornarPagamento", "CancelarExecucao");

    // compensações na ordem em que foram gravadas na outbox
    private List<OutboxDatabase> compensacoes() {
        return outboxNovas().stream().filter(o -> COMPENSACOES.contains(o.getTipo())).toList();
    }

    private void esperaCompensacao(int indice, String tipo, String destino) {
        assertThat(compensacoes()).hasSize(indice + 1);
        OutboxDatabase o = compensacoes().get(indice);
        assertThat(o.getTipo()).isEqualTo(tipo);
        assertThat(o.getDestino()).isEqualTo(destino);
        assertThat(o.getCorpo()).contains("\"sagaId\":\"" + sagaId + "\"", "\"motivo\":\"" + saga().getMotivo() + "\"");
    }

    @Test
    void equipeCancelaNoInicioEncerraODiagnostico() throws Exception {
        abrir();
        mvc.perform(post("/ordensDeServico/" + osId + "/cancelar"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("RECEBIDA"));
        assertThat(saga().getEstado()).isEqualTo(EstadoSaga.COMPENSANDO);
        assertThat(saga().getMotivo()).isEqualTo("Cancelada pela equipe");
        esperaCompensacao(0, "EncerrarDiagnostico", "execution");

        mvc.perform(post("/ordensDeServico/" + osId + "/cancelar")).andExpect(status().isConflict());
        mvc.perform(post("/ordensDeServico/" + osId + "/entregar")).andExpect(status().isUnprocessableContent());

        // resposta do caminho feliz que chega atrasada não muda nada
        responder("DiagnosticoIniciado", "{}");
        statusDaOs("RECEBIDA");

        responder("DiagnosticoEncerrado", "{}");
        statusDaOs("CANCELADA");
        assertThat(saga().getEstado()).isEqualTo(EstadoSaga.COMPENSADA);

        mvc.perform(get("/ordensDeServico/" + osId + "/saga"))
                .andExpect(jsonPath("$.compensacoesPendentes.length()").value(0))
                .andExpect(jsonPath("$.eventos[1].tipo").value("COMPENSACAO"))
                .andExpect(jsonPath("$.eventos[1].payload.motivo").value("Cancelada pela equipe"))
                .andExpect(jsonPath("$.eventos[2].mensagem").value("DiagnosticoEncerrado"));
        mvc.perform(post("/ordensDeServico/" + osId + "/cancelar")).andExpect(status().isUnprocessableContent());
        mvc.perform(post("/ordensDeServico/" + osId + "/entregar")).andExpect(jsonPath("$.status").value("DEVOLVIDO"));
    }

    @Test
    void orcamentoRecusadoCancelaOrcamentoEDiagnostico() throws Exception {
        abrir();
        avancarAte("OrcamentoGerado");
        responder("OrcamentoRecusado", "{\"motivo\":\"caro\"}");
        assertThat(saga().getMotivo()).isEqualTo("Orçamento recusado pelo cliente");
        esperaCompensacao(0, "CancelarOrcamento", "billing");

        // confirmação de outra compensação não avança
        responder("DiagnosticoEncerrado", "{}");
        assertThat(compensacoes()).hasSize(1);

        responder("OrcamentoCancelado", "{}");
        esperaCompensacao(1, "EncerrarDiagnostico", "execution");
        statusDaOs("AGUARDANDO_APROVACAO");
        responder("DiagnosticoEncerrado", "{}");
        statusDaOs("CANCELADA");
    }

    @Test
    void aquisicaoRecusadaLiberaAsReservasPrimeiro() throws Exception {
        abrir();
        avancarAte("OrcamentoAprovado");
        responder("AquisicaoNecessaria", "{}");
        responder("AquisicaoRecusada", "{}");
        esperaCompensacao(0, "LiberarReservas", "execution");
        responder("ReservasLiberadas", "{}");
        esperaCompensacao(1, "CancelarOrcamento", "billing");
        responder("OrcamentoCancelado", "{}");
        esperaCompensacao(2, "EncerrarDiagnostico", "execution");
        responder("DiagnosticoEncerrado", "{}");
        statusDaOs("CANCELADA");
    }

    @Test
    void cobrancaQueFalhouNaoECancelada() throws Exception {
        abrir();
        avancarAte("ItensReservados");
        responder("CobrancaFalhou", "{}");
        assertThat(saga().getMotivo()).isEqualTo("Falha ao criar a cobrança");
        esperaCompensacao(0, "LiberarReservas", "execution");
        assertThat(saga().getCompensacoesPendentes()).isEqualTo("LiberarReservas,CancelarOrcamento,EncerrarDiagnostico");
    }

    @Test
    void pagamentoRecusadoDesfazOsQuatroPassos() throws Exception {
        abrir();
        avancarAte("CobrancaCriada");
        responder("PagamentoRecusado", "{\"motivo\":\"cc_rejected\"}");
        esperaCompensacao(0, "CancelarCobranca", "billing");
        // pagamento aprovado no meio da corrida: o billing estorna e responde PagamentoEstornado
        responder("PagamentoEstornado", "{\"valor\":310.00}");
        esperaCompensacao(1, "LiberarReservas", "execution");
        responder("ReservasLiberadas", "{}");
        responder("OrcamentoCancelado", "{}");
        responder("DiagnosticoEncerrado", "{}");
        statusDaOs("CANCELADA");
        assertThat(saga().getEstado()).isEqualTo(EstadoSaga.COMPENSADA);
    }

    @Test
    void equipeCancelaDepoisDoPagamentoEstornaEDevolve() throws Exception {
        abrir();
        avancarAte("ExecucaoIniciada");
        statusDaOs("EM_EXECUCAO");
        mvc.perform(post("/ordensDeServico/" + osId + "/cancelar")).andExpect(status().isAccepted());

        esperaCompensacao(0, "CancelarExecucao", "execution");
        responder("ExecucaoCancelada", "{}");
        esperaCompensacao(1, "EstornarPagamento", "billing");
        responder("PagamentoEstornado", "{}");
        esperaCompensacao(2, "LiberarReservas", "execution");
        responder("ReservasLiberadas", "{}");
        esperaCompensacao(3, "CancelarOrcamento", "billing");
        responder("OrcamentoCancelado", "{}");

        statusDaOs("CANCELADA");
        assertThat(compensacoes()).hasSize(4);
        mvc.perform(post("/ordensDeServico/" + osId + "/entregar")).andExpect(jsonPath("$.status").value("DEVOLVIDO"));
        assertThat(comandos("EmitirNotaFiscal")).isEmpty();
    }

    @Test
    void osFinalizadaNaoPodeSerCancelada() throws Exception {
        abrir();
        avancarAte("ExecucaoIniciada");
        responder("ExecucaoFinalizada", "{}");
        mvc.perform(post("/ordensDeServico/" + osId + "/cancelar")).andExpect(status().isUnprocessableContent());
        assertThat(compensacoes()).isEmpty();
    }
}
