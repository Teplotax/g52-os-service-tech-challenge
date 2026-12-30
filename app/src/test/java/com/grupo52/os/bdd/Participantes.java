package com.grupo52.os.bdd;

import com.grupo52.os.gateway.database.model.OutboxDatabase;
import com.grupo52.os.gateway.database.repository.OutboxRepository;
import com.grupo52.os.messaging.Despachante;
import io.cucumber.spring.ScenarioScope;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

// faz o papel do Billing e do Execution: lê os comandos que a saga enviou e responde como eles
@Component
@ScenarioScope
public class Participantes {

    // o que cada serviço responde sozinho, sem esperar ninguém
    private static final Map<String, String> AUTOMATICAS = Map.of(
            "IniciarDiagnostico", "DiagnosticoIniciado",
            "GerarOrcamento", "OrcamentoGerado",
            "LiberarParaExecucao", "ExecucaoEnfileirada",
            "CriarCobranca", "CobrancaCriada",
            "EmitirNotaFiscal", "NotaFiscalEmitida",
            "CancelarExecucao", "ExecucaoCancelada",
            "LiberarReservas", "ReservasLiberadas",
            "CancelarOrcamento", "OrcamentoCancelado",
            "EncerrarDiagnostico", "DiagnosticoEncerrado");
    private static final Set<String> DO_BILLING = Set.of(
            "GerarOrcamento", "CriarCobranca", "EmitirNotaFiscal", "CancelarOrcamento");

    private final OutboxRepository outbox;
    private final Despachante despachante;
    private final ObjectMapper json;

    private final Set<UUID> lidas = new HashSet<>();
    private final List<JsonNode> recebidos = new ArrayList<>();
    private long osId;
    private boolean temPecas = true;

    Participantes(OutboxRepository outbox, Despachante despachante, ObjectMapper json) {
        this.outbox = outbox;
        this.despachante = despachante;
        this.json = json;
    }

    void atender(long osId) {
        this.osId = osId;
        trabalhar();
    }

    void estoque(boolean temPecas) {
        this.temPecas = temPecas;
    }

    // resposta que depende de alguém (cliente, mecânico, almoxarifado, Mercado Pago)
    void responder(String tipo, String payload) {
        enviar(tipo, payload);
        trabalhar();
    }

    // atende os comandos novos até a saga ficar esperando alguém
    void trabalhar() {
        List<OutboxDatabase> novas;
        while (!(novas = novas()).isEmpty()) {
            for (OutboxDatabase o : novas) {
                lidas.add(o.getId());
                JsonNode comando = json.readTree(o.getCorpo());
                recebidos.add(comando);
                String esperado = DO_BILLING.contains(o.getTipo()) ? "billing" : "execution";
                if (!esperado.equals(o.getDestino())) {
                    throw new AssertionError(o.getTipo() + " foi para " + o.getDestino());
                }
                if (o.getTipo().equals("ReservarItens")) {
                    enviar(temPecas ? "ItensReservados" : "AquisicaoNecessaria", "{}");
                } else {
                    enviar(AUTOMATICAS.get(o.getTipo()), "{}");
                }
            }
        }
    }

    List<String> comandos() {
        return recebidos.stream().map(c -> c.get("type").asString()).toList();
    }

    JsonNode ultimo(String tipo) {
        return recebidos.stream().filter(c -> c.get("type").asString().equals(tipo)).reduce((a, b) -> b)
                .orElseThrow(() -> new AssertionError(tipo + " não foi enviado: " + comandos())).get("payload");
    }

    private List<OutboxDatabase> novas() {
        return outbox.findAll().stream()
                .filter(o -> !o.getDestino().equals("auth") && !lidas.contains(o.getId()))
                .filter(o -> json.readTree(o.getCorpo()).get("osId").asLong() == osId)
                .sorted(Comparator.comparing(OutboxDatabase::getCriadoEm))
                .toList();
    }

    private void enviar(String tipo, String payload) {
        String saga = recebidos.getFirst().get("sagaId").asString();
        despachante.processar("""
                {"messageId":"%s","type":"%s","sagaId":"%s","osId":%d,"correlationId":"bdd",
                 "occurredAt":"2026-12-30T10:00:00Z","producer":"bdd","payload":%s}
                """.formatted(UUID.randomUUID(), tipo, saga, osId, payload));
    }
}
