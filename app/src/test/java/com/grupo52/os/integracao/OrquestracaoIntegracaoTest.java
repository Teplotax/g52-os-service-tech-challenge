package com.grupo52.os.integracao;

import com.grupo52.os.domain.Saga;
import com.grupo52.os.domain.enums.EstadoSaga;
import com.grupo52.os.domain.enums.PassoSaga;
import com.grupo52.os.gateway.SagaGateway;
import com.grupo52.os.gateway.database.model.OutboxDatabase;
import com.grupo52.os.messaging.Despachante;
import com.grupo52.os.messaging.Limpeza;
import com.grupo52.os.messaging.MensagemDuplicada;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class OrquestracaoIntegracaoTest extends IntegracaoBase {

    private static final String SERVICOS = """
            [{"servicoId":1,"nome":"Troca de pastilha","horasTecnicas":1.5,"precoHoras":150.00,
              "itens":[{"sku":"P-1","nome":"Pastilha","tipo":"PECA","quantidade":2,"precoUnitario":80.00}],"total":310.00}]""";

    @Autowired
    private Despachante despachante;

    @Autowired
    private SagaGateway sagaGateway;

    @Autowired
    private Limpeza limpeza;

    @Autowired
    private JdbcTemplate jdbc;

    private long osId;
    private String sagaId;

    private void abrir() throws Exception {
        String tag = "O-" + UUID.randomUUID().toString().substring(0, 8);
        String corpo = postJson("/ordensDeServico", "{\"placa\":\"ABC1A23\",\"sintomas\":\"freio\",\"tagChave\":\"" + tag + "\"}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        osId = Long.parseLong(corpo.replaceAll(".*?\"id\":(\\d+).*", "$1"));
        sagaId = saga().getId().toString();
    }

    private Saga saga() {
        return sagaGateway.buscarPorOs(osId).orElseThrow();
    }

    private String responder(String tipo, String payload) {
        return responder(tipo, payload, sagaId, osId);
    }

    private String responder(String tipo, String payload, String saga, long os) {
        String id = UUID.randomUUID().toString();
        despachante.processar("""
                {"messageId":"%s","type":"%s","sagaId":"%s","osId":%d,"correlationId":"req-1",
                 "occurredAt":"2026-12-14T10:00:00Z","producer":"teste","payload":%s}""".formatted(id, tipo, saga, os, payload));
        return id;
    }

    private void statusDaOs(String status) throws Exception {
        mvc.perform(get("/ordensDeServico/" + osId)).andExpect(jsonPath("$.status").value(status));
    }

    private List<OutboxDatabase> comandos(String tipo) {
        return outboxNovas().stream().filter(o -> o.getTipo().equals(tipo)).toList();
    }

    @Test
    void caminhoFelizDoDiagnosticoAteANotaFiscal() throws Exception {
        abrir();

        responder("DiagnosticoIniciado", "{}");
        statusDaOs("EM_DIAGNOSTICO");
        assertThat(saga().getPassoAtual()).isEqualTo(PassoSaga.DIAGNOSTICO);

        responder("DiagnosticoConcluido", "{\"servicos\":" + SERVICOS + ",\"precoHora\":100.00,\"total\":310.00}");
        OutboxDatabase gerar = comandos("GerarOrcamento").getFirst();
        assertThat(gerar.getDestino()).isEqualTo("billing");
        assertThat(gerar.getCorrelationId()).isEqualTo(saga().getCorrelationId());
        assertThat(gerar.getCorpo()).contains("\"sagaId\":\"" + sagaId + "\"", "\"documento\":\"55563271064\"",
                "\"placa\":\"ABC1A23\"", "\"precoHora\":100.00", "\"sku\":\"P-1\"", "\"horasTecnicas\":1.5", "\"precoUnitario\":80.00",
                "\"nome\":\"Maria Oliveira\"", "\"modelo\":\"Corolla\"");
        statusDaOs("EM_DIAGNOSTICO");

        responder("OrcamentoGerado", "{\"orcamentoId\":5,\"total\":310.00,\"servicos\":[]}");
        statusDaOs("AGUARDANDO_APROVACAO");
        mvc.perform(get("/ordensDeServico/" + osId)).andExpect(jsonPath("$.valorOrcamento").value(310.00));

        responder("OrcamentoAprovado", "{\"orcamentoId\":5,\"servicos\":[1],\"valor\":310.00}");
        assertThat(comandos("ReservarItens").getFirst().getCorpo()).contains("\"payload\":{\"servicos\":[1]}");
        assertThat(comandos("ReservarItens").getFirst().getDestino()).isEqualTo("execution");

        responder("AquisicaoNecessaria", "{\"faltantes\":[]}");
        statusDaOs("AGUARDANDO_AQUISICAO");

        responder("ItensReservados", "{\"servicos\":[1],\"itens\":[{\"sku\":\"P-1\",\"quantidade\":2}]}");
        assertThat(comandos("CriarCobranca").getFirst().getCorpo()).contains("\"valor\":310.00", "\"servicos\":[1]");

        responder("CobrancaCriada", "{\"pagamentoId\":3,\"valor\":310.00,\"link\":\"https://mp\"}");
        statusDaOs("AGUARDANDO_PAGAMENTO");

        responder("PagamentoConfirmado", "{\"pagamentoId\":3,\"valor\":310.00}");
        statusDaOs("APROVADA");
        assertThat(comandos("LiberarParaExecucao")).hasSize(1);

        responder("ExecucaoEnfileirada", "{}");
        assertThat(saga().getPassoAtual()).isEqualTo(PassoSaga.INICIO_EXECUCAO);
        responder("ExecucaoIniciada", "{}");
        statusDaOs("EM_EXECUCAO");
        responder("ExecucaoFinalizada", "{}");
        statusDaOs("FINALIZADA");
        assertThat(saga().getEstado()).isEqualTo(EstadoSaga.CONCLUIDA);

        mvc.perform(post("/ordensDeServico/" + osId + "/entregar")).andExpect(jsonPath("$.status").value("ENTREGUE"));
        assertThat(comandos("EmitirNotaFiscal")).singleElement()
                .satisfies(o -> assertThat(o.getDestino()).isEqualTo("billing"));
        responder("NotaFiscalEmitida", "{\"numero\":\"NF-2026-000001\",\"valor\":310.00}");

        mvc.perform(get("/ordensDeServico/" + osId + "/saga"))
                .andExpect(jsonPath("$.estado").value("CONCLUIDA"))
                .andExpect(jsonPath("$.passoAtual").value("FIM"))
                .andExpect(jsonPath("$.eventos.length()").value(18))
                .andExpect(jsonPath("$.eventos[2].mensagem").value("DiagnosticoConcluido"))
                .andExpect(jsonPath("$.eventos[3].mensagem").value("GerarOrcamento"))
                .andExpect(jsonPath("$.eventos[17].mensagem").value("NotaFiscalEmitida"))
                .andExpect(jsonPath("$.eventos[17].payload.numero").value("NF-2026-000001"));
        mvc.perform(get("/ordensDeServico/" + osId)).andExpect(jsonPath("$.historico.length()").value(9));
    }

    @Test
    void repetidaDesfazENaoMudaNada() throws Exception {
        abrir();
        String id = UUID.randomUUID().toString();
        String corpo = """
                {"messageId":"%s","type":"DiagnosticoIniciado","sagaId":"%s","osId":%d,"payload":{}}""".formatted(id, sagaId, osId);
        despachante.processar(corpo);
        assertThatThrownBy(() -> despachante.processar(corpo)).isInstanceOf(MensagemDuplicada.class);
        assertThat(saga().getEventos()).hasSize(2);
    }

    @Test
    void foraDoPassoOuDeOutraSagaEIgnorada() throws Exception {
        abrir();
        responder("OrcamentoGerado", "{\"total\":10}");
        responder("DiagnosticoIniciado", "{}", UUID.randomUUID().toString(), osId);
        responder("DiagnosticoIniciado", "{}", sagaId, 999);
        responder("TipoQueNaoExiste", "{}");

        statusDaOs("RECEBIDA");
        assertThat(saga().getEventos()).hasSize(1);
        assertThat(saga().getPassoAtual()).isEqualTo(PassoSaga.INICIAR_DIAGNOSTICO);
        assertThat(jdbc.queryForObject("select count(*) from os.mensagem_processada", Integer.class)).isEqualTo(4);
    }

    @Test
    void respostaQueChegaAntesDaAnteriorAindaAvanca() throws Exception {
        abrir();
        responder("DiagnosticoConcluido", "{\"servicos\":" + SERVICOS + ",\"precoHora\":100.00}");
        statusDaOs("EM_DIAGNOSTICO");
        responder("DiagnosticoIniciado", "{}");
        assertThat(saga().getPassoAtual()).isEqualTo(PassoSaga.GERAR_ORCAMENTO);

        responder("OrcamentoAprovado", "{\"servicos\":[1],\"valor\":310.00}");
        statusDaOs("AGUARDANDO_APROVACAO");
        responder("ItensReservados", "{\"servicos\":[1]}");
        responder("PagamentoConfirmado", "{}");
        statusDaOs("APROVADA");
        responder("ExecucaoIniciada", "{}");
        statusDaOs("EM_EXECUCAO");

        abrir();
        responder("DiagnosticoConcluido", "{\"servicos\":[]}");
        responder("OrcamentoGerado", "{\"total\":0}");
        responder("OrcamentoAprovado", "{\"servicos\":[]}");
        responder("ItensReservados", "{}");
        responder("CobrancaCriada", "{}");
        responder("PagamentoConfirmado", "{}");
        responder("ExecucaoEnfileirada", "{}");
        responder("ExecucaoFinalizada", "{}");
        statusDaOs("FINALIZADA");
        assertThat(saga().getEstado()).isEqualTo(EstadoSaga.CONCLUIDA);
    }

    @Test
    void osCanceladaPelaEquipeIgnoraAsRespostas() throws Exception {
        abrir();
        mvc.perform(post("/ordensDeServico/" + osId + "/cancelar")).andExpect(status().isOk());
        responder("DiagnosticoIniciado", "{}");
        statusDaOs("CANCELADA");
        assertThat(saga().getEventos()).hasSize(1);

        // devolvida não pede nota fiscal
        mvc.perform(post("/ordensDeServico/" + osId + "/entregar")).andExpect(jsonPath("$.status").value("DEVOLVIDO"));
        assertThat(comandos("EmitirNotaFiscal")).isEmpty();
    }

    @Test
    void osSemSagaEntregaSemPedirNotaFiscal() throws Exception {
        abrir();
        for (String r : List.of("DiagnosticoConcluido", "OrcamentoAprovado", "ItensReservados",
                "PagamentoConfirmado", "ExecucaoIniciada", "ExecucaoFinalizada")) {
            responder(r, "{}");
        }
        jdbc.update("delete from os.saga_evento");
        jdbc.update("delete from os.saga");
        mvc.perform(post("/ordensDeServico/" + osId + "/entregar")).andExpect(jsonPath("$.status").value("ENTREGUE"));
        assertThat(comandos("EmitirNotaFiscal")).isEmpty();
    }

    @Test
    void envelopeIncompletoEDescartado() {
        despachante.processar("{\"type\":\"DiagnosticoIniciado\",\"osId\":1}");
        despachante.processar("{\"messageId\":\"x\",\"osId\":1}");
        despachante.processar("{\"messageId\":\"x\",\"type\":\"DiagnosticoIniciado\"}");
        assertThat(jdbc.queryForObject("select count(*) from os.mensagem_processada", Integer.class)).isZero();
    }

    @Test
    void messageIdForaDoFormatoNaoQuebra() throws Exception {
        abrir();
        despachante.processar("""
                {"messageId":"nao-e-uuid","type":"DiagnosticoIniciado","osId":%d}""".formatted(osId));
        statusDaOs("EM_DIAGNOSTICO");
        assertThat(saga().getEventos().get(1).getMessageId()).isNull();
        assertThat(saga().getEventos().get(1).getPayload()).isNull();
    }

    @Test
    void limpezaApagaSoOQueTemMaisDeSeteDias() throws Exception {
        abrir();
        responder("DiagnosticoIniciado", "{}");
        LocalDateTime velho = LocalDateTime.now().minusDays(8);
        jdbc.update("update os.outbox set enviado_em = ?", velho);
        jdbc.update("update os.mensagem_processada set processada_em = ?", velho);
        responder("DiagnosticoConcluido", "{\"servicos\":[]}");

        limpeza.limpar();
        limpeza.limpar();

        assertThat(outboxRepository.findAll()).singleElement()
                .satisfies(o -> assertThat(o.getTipo()).isEqualTo("GerarOrcamento"));
        assertThat(jdbc.queryForObject("select count(*) from os.mensagem_processada", Integer.class)).isEqualTo(1);
    }
}
