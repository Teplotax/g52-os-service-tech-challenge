package com.grupo52.os.bdd;

import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.E;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class OrdemPassos {

    private static final String REAIS = "R$ {bigdecimal}";
    private static final List<String> COMPENSACOES = List.of(
            "CancelarExecucao", "LiberarReservas", "CancelarOrcamento", "EncerrarDiagnostico");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private Participantes participantes;

    @Autowired
    private ObjectMapper json;

    private long osId;
    private BigDecimal valor;

    @Dado("que a equipe abriu uma OS para o veículo {string} com o sintoma {string}")
    public void abrir(String placa, String sintoma) throws Exception {
        String tag = "BDD-" + UUID.randomUUID().toString().substring(0, 8);
        String corpo = mvc.perform(post("/ordensDeServico").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"placa\":\"%s\",\"sintomas\":\"%s\",\"tagChave\":\"%s\"}".formatted(placa, sintoma, tag)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        osId = json.readTree(corpo).get("id").asLong();
        participantes.atender(osId);
    }

    @Dado("que o estoque tem as peças")
    public void comPecas() {
        participantes.estoque(true);
    }

    @Dado("que falta peça no estoque")
    public void semPecas() {
        participantes.estoque(false);
    }

    @Quando("o mecânico conclui o diagnóstico com um serviço de " + REAIS)
    public void diagnosticar(BigDecimal valor) {
        this.valor = valor;
        participantes.responder("DiagnosticoConcluido", """
                {"total":%s,"precoHora":100.00,"servicos":[{"servicoId":1,"nome":"Troca de pastilha",
                 "horasTecnicas":1.5,"precoHoras":150.00,"itens":[{"sku":"P-1","nome":"Pastilha","tipo":"PECA",
                 "quantidade":2,"precoUnitario":80.00}],"total":%s}]}""".formatted(valor, valor));
    }

    @Então("o cliente recebe um orçamento de " + REAIS)
    public void orcamento(BigDecimal valor) {
        JsonNode comando = participantes.ultimo("GerarOrcamento");
        assertThat(comando.at("/cliente/email").asString()).isEqualTo("maria.oliveira@email.com");
        assertThat(comando.at("/servicos/0/total").decimalValue()).isEqualByComparingTo(valor);
    }

    @Quando("o cliente aprova o orçamento")
    public void aprovar() {
        participantes.responder("OrcamentoAprovado", "{\"orcamentoId\":1,\"servicos\":[1],\"valor\":" + valor + "}");
        assertThat(participantes.ultimo("ReservarItens").at("/servicos/0").asLong()).isEqualTo(1);
    }

    @Quando("o cliente recusa o orçamento")
    public void recusar() {
        participantes.responder("OrcamentoRecusado", "{}");
    }

    @Quando("o almoxarifado confirma a compra")
    public void confirmarCompra() {
        participantes.responder("ItensReservados", "{\"servicos\":[1]}");
    }

    @Quando("o almoxarifado recusa a compra")
    public void recusarCompra() {
        participantes.responder("AquisicaoRecusada", "{}");
    }

    @Quando("o mecânico inicia o serviço")
    public void iniciar() {
        assertThat(participantes.comandos()).contains("LiberarParaExecucao");
        participantes.responder("ExecucaoIniciada", "{}");
    }

    @Quando("o mecânico finaliza o serviço")
    public void finalizar() {
        assertThat(participantes.comandos()).doesNotContain("CriarCobranca");
        participantes.responder("ExecucaoFinalizada", "{}");
    }

    @Então("o cliente recebe uma cobrança de " + REAIS)
    public void cobranca(BigDecimal valor) {
        assertThat(participantes.ultimo("CriarCobranca").get("valor").decimalValue()).isEqualByComparingTo(valor);
    }

    @Quando("o pagamento é aprovado")
    public void pagar() {
        participantes.responder("PagamentoConfirmado", "{\"valor\":" + valor + "}");
    }

    @Quando("o pagamento é recusado")
    public void recusarPagamento() {
        participantes.responder("PagamentoRecusado", "{\"motivo\":\"cc_rejected\"}");
    }

    @Quando("a equipe entrega o veículo")
    public void entregar() throws Exception {
        pedir("entregar").andExpect(status().isOk());
        participantes.trabalhar();
    }

    @Quando("a equipe cancela a OS")
    public void cancelar() throws Exception {
        pedir("cancelar").andExpect(status().isAccepted());
        participantes.trabalhar();
    }

    @E("a equipe não consegue entregar o veículo")
    public void naoEntrega() throws Exception {
        pedir("entregar").andExpect(status().isUnprocessableContent());
    }

    @E("a equipe não consegue cancelar a OS")
    public void naoCancela() throws Exception {
        pedir("cancelar").andExpect(status().isUnprocessableContent());
    }

    @Então("a OS fica {string}")
    public void statusDaOs(String status) throws Exception {
        assertThat(consultar("").get("status").asString()).isEqualTo(status);
    }

    @E("a saga termina {string}")
    public void estadoDaSaga(String estado) throws Exception {
        assertThat(consultar("/saga").get("estado").asString()).isEqualTo(estado);
    }

    @E("a nota fiscal é emitida")
    public void notaFiscal() {
        participantes.ultimo("EmitirNotaFiscal");
    }

    @Então("a saga desfaz, nesta ordem:")
    public void desfaz(List<String> esperadas) {
        assertThat(desfeitos()).isEqualTo(esperadas);
    }

    @E("nada é desfeito")
    public void nadaDesfeito() {
        assertThat(desfeitos()).isEmpty();
    }

    @E("o histórico da OS é:")
    public void historico(List<String> esperado) throws Exception {
        assertThat(consultar("").get("historico").valueStream().map(h -> h.get("status").asString())).isEqualTo(esperado);
    }

    private List<String> desfeitos() {
        return participantes.comandos().stream().filter(COMPENSACOES::contains).toList();
    }

    private ResultActions pedir(String acao) throws Exception {
        return mvc.perform(post("/ordensDeServico/" + osId + "/" + acao));
    }

    private JsonNode consultar(String sufixo) throws Exception {
        return json.readTree(mvc.perform(get("/ordensDeServico/" + osId + sufixo)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }
}
