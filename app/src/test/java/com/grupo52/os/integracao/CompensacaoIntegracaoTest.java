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
            "LiberarReservas", "CancelarExecucao");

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
    void pagamentoRecusadoNaoDesfazNadaEOClienteTentaDeNovo() throws Exception {
        abrir();
        avancarAte("CobrancaCriada");
        responder("PagamentoRecusado", "{\"motivo\":\"cc_rejected\"}");
        statusDaOs("AGUARDANDO_PAGAMENTO");
        assertThat(saga().getEstado()).isEqualTo(EstadoSaga.EM_ANDAMENTO);
        assertThat(compensacoes()).isEmpty();
        mvc.perform(get("/ordensDeServico/" + osId + "/saga"))
                .andExpect(jsonPath("$.passoAtual").value("PAGAMENTO"))
                .andExpect(jsonPath("$.eventos[-1:].mensagem").value("PagamentoRecusado"));

        responder("PagamentoConfirmado", "{}");
        statusDaOs("PAGA");
        assertThat(saga().getEstado()).isEqualTo(EstadoSaga.CONCLUIDA);
    }

    @Test
    void equipeCancelaDuranteAExecucaoEDevolve() throws Exception {
        abrir();
        avancarAte("ExecucaoIniciada");
        statusDaOs("EM_EXECUCAO");
        mvc.perform(post("/ordensDeServico/" + osId + "/cancelar")).andExpect(status().isAccepted());

        esperaCompensacao(0, "CancelarExecucao", "execution");
        responder("ExecucaoCancelada", "{}");
        esperaCompensacao(1, "LiberarReservas", "execution");
        responder("ReservasLiberadas", "{}");
        esperaCompensacao(2, "CancelarOrcamento", "billing");
        responder("OrcamentoCancelado", "{}");

        statusDaOs("CANCELADA");
        assertThat(compensacoes()).hasSize(3);
        mvc.perform(post("/ordensDeServico/" + osId + "/entregar")).andExpect(jsonPath("$.status").value("DEVOLVIDO"));
        assertThat(comandos("EmitirNotaFiscal")).isEmpty();
    }

    @Test
    void servicoProntoNaoPodeSerCancelado() throws Exception {
        abrir();
        avancarAte("ExecucaoFinalizada");
        for (String r : List.of("CobrancaCriada", "PagamentoConfirmado")) {
            mvc.perform(post("/ordensDeServico/" + osId + "/cancelar")).andExpect(status().isUnprocessableContent());
            responder(r, "{}");
        }
        mvc.perform(post("/ordensDeServico/" + osId + "/cancelar")).andExpect(status().isUnprocessableContent());
        statusDaOs("PAGA");
        assertThat(compensacoes()).isEmpty();
    }
}
