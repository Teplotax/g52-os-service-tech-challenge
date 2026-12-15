package com.grupo52.os.integracao;

import com.grupo52.os.domain.Saga;
import com.grupo52.os.domain.enums.TipoEventoSaga;
import com.grupo52.os.gateway.SagaGateway;
import com.grupo52.os.gateway.database.model.OutboxDatabase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.http.MediaType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SagaIntegracaoTest extends IntegracaoBase {

    @Autowired
    private SagaGateway sagaGateway;

    @Test
    void aberturaIniciaASagaEPedeODiagnostico() throws Exception {
        String corpo = mvc.perform(post("/ordensDeServico").header("x-correlationid", "req-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"placa\":\"ABC1A23\",\"sintomas\":\"barulho no freio\",\"tagChave\":\"S-1\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(corpo.replaceAll(".*?\"id\":(\\d+).*", "$1"));

        List<OutboxDatabase> novas = outboxNovas();
        assertThat(novas).hasSize(1);
        OutboxDatabase msg = novas.getFirst();
        assertThat(msg.getDestino()).isEqualTo("execution");
        assertThat(msg.getTipo()).isEqualTo("IniciarDiagnostico");
        assertThat(msg.getCorrelationId()).isEqualTo("req-123");
        assertThat(msg.getCorpo())
                .contains("\"osId\":" + id, "\"correlationId\":\"req-123\"", "\"producer\":\"os-service\"",
                        "\"placa\":\"ABC1A23\"", "\"observacoes\":\"barulho no freio\"")
                .containsPattern("\"sagaId\":\"[0-9a-f-]{36}\"")
                .containsPattern("\"modeloId\":\\d+");

        mvc.perform(get("/ordensDeServico/" + id + "/saga"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.osId").value(id))
                .andExpect(jsonPath("$.estado").value("EM_ANDAMENTO"))
                .andExpect(jsonPath("$.passoAtual").value("INICIAR_DIAGNOSTICO"))
                .andExpect(jsonPath("$.compensacoesPendentes.length()").value(0))
                .andExpect(jsonPath("$.eventos.length()").value(1))
                .andExpect(jsonPath("$.eventos[0].tipo").value("COMANDO"))
                .andExpect(jsonPath("$.eventos[0].mensagem").value("IniciarDiagnostico"))
                .andExpect(jsonPath("$.eventos[0].messageId").value(msg.getId().toString()))
                .andExpect(jsonPath("$.eventos[0].payload.veiculo.placa").value("ABC1A23"));
    }

    @Test
    void aberturaComErroNaoDeixaSagaNemComando() throws Exception {
        postJson("/ordensDeServico", "{\"placa\":\"ZZZ9Z99\",\"tagChave\":\"S-1\"}").andExpect(status().isNotFound());
        assertThat(outboxNovas()).isEmpty();
    }

    @Test
    void sagaDeOsInexistenteDa404() throws Exception {
        mvc.perform(get("/ordensDeServico/999/saga")).andExpect(status().isNotFound());
    }

    @Test
    void salvarSoAcrescentaEventosNovosERecusaVersaoVelha() throws Exception {
        postJson("/ordensDeServico", "{\"placa\":\"ABC1A23\",\"tagChave\":\"S-1\"}").andExpect(status().isCreated());
        Long osId = outboxNovas().getFirst().getCorpo().replaceAll(".*?\"osId\":(\\d+).*", "$1").transform(Long::valueOf);

        Saga velha = sagaGateway.buscarPorOs(osId).orElseThrow();
        Saga atual = sagaGateway.buscarPorOs(osId).orElseThrow();
        atual.registrar(TipoEventoSaga.RESPOSTA, "DiagnosticoIniciado", UUID.randomUUID(), "{}", LocalDateTime.now());
        Saga salva = sagaGateway.salvar(atual);

        assertThat(salva.getEventos()).hasSize(2);
        assertThat(salva.getVersao()).isGreaterThan(velha.getVersao());
        assertThatThrownBy(() -> sagaGateway.salvar(velha)).isInstanceOf(ObjectOptimisticLockingFailureException.class);
    }
}
