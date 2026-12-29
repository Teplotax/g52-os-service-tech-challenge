package com.grupo52.os.integracao;

import com.grupo52.os.domain.Saga;
import com.grupo52.os.gateway.SagaGateway;
import com.grupo52.os.gateway.database.model.OutboxDatabase;
import com.grupo52.os.messaging.Despachante;
import com.grupo52.os.messaging.Limpeza;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// abre uma OS e simula as respostas do Billing e do Execution
abstract class SagaIntegracaoBase extends IntegracaoBase {

    protected static final String SERVICOS = """
            [{"servicoId":1,"nome":"Troca de pastilha","horasTecnicas":1.5,"precoHoras":150.00,
              "itens":[{"sku":"P-1","nome":"Pastilha","tipo":"PECA","quantidade":2,"precoUnitario":80.00}],"total":310.00}]""";

    @Autowired
    protected Despachante despachante;

    @Autowired
    protected SagaGateway sagaGateway;

    @Autowired
    protected Limpeza limpeza;

    @Autowired
    protected JdbcTemplate jdbc;

    protected long osId;
    protected String sagaId;

    protected void abrir() throws Exception {
        String tag = "O-" + UUID.randomUUID().toString().substring(0, 8);
        String corpo = postJson("/ordensDeServico", "{\"placa\":\"ABC1A23\",\"sintomas\":\"freio\",\"tagChave\":\"" + tag + "\"}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        osId = Long.parseLong(corpo.replaceAll(".*?\"id\":(\\d+).*", "$1"));
        sagaId = saga().getId().toString();
    }

    protected Saga saga() {
        return sagaGateway.buscarPorOs(osId).orElseThrow();
    }

    protected String responder(String tipo, String payload) {
        return responder(tipo, payload, sagaId, osId);
    }

    protected String responder(String tipo, String payload, String saga, long os) {
        String id = UUID.randomUUID().toString();
        despachante.processar("""
                {"messageId":"%s","type":"%s","sagaId":"%s","osId":%d,"correlationId":"req-1",
                 "occurredAt":"2026-12-14T10:00:00Z","producer":"teste","payload":%s}""".formatted(id, tipo, saga, os, payload));
        return id;
    }

    protected void statusDaOs(String status) throws Exception {
        mvc.perform(get("/ordensDeServico/" + osId)).andExpect(jsonPath("$.status").value(status));
    }

    protected List<OutboxDatabase> comandos(String tipo) {
        return outboxNovas().stream().filter(o -> o.getTipo().equals(tipo)).toList();
    }

    // leva a saga até o passo informado pelo caminho feliz
    protected void avancarAte(String ultimaResposta) {
        for (String r : List.of("DiagnosticoIniciado", "DiagnosticoConcluido", "OrcamentoGerado", "OrcamentoAprovado",
                "ItensReservados", "ExecucaoEnfileirada", "ExecucaoIniciada", "ExecucaoFinalizada", "CobrancaCriada",
                "PagamentoConfirmado")) {
            responder(r, "{}");
            if (r.equals(ultimaResposta)) return;
        }
    }
}
