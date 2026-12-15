package com.grupo52.os.integracao;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class OrdemIntegracaoTest extends IntegracaoBase {

    @Autowired
    private JdbcTemplate jdbc;

    private long abrir(String placa, String tag) throws Exception {
        MvcResult r = postJson("/ordensDeServico",
                "{\"placa\":\"%s\",\"sintomas\":\"barulho no freio\",\"tagChave\":\"%s\"}".formatted(placa, tag))
                .andExpect(status().isCreated())
                .andReturn();
        String corpo = r.getResponse().getContentAsString();
        return Long.parseLong(corpo.replaceAll(".*?\"id\":(\\d+).*", "$1"));
    }

    @Test
    void abreOsRecebida() throws Exception {
        postJson("/ordensDeServico", "{\"placa\":\"abc1a23\",\"sintomas\":\"luz acesa\",\"tagChave\":\"A-1\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("RECEBIDA"))
                .andExpect(jsonPath("$.clienteId").value(1))
                .andExpect(jsonPath("$.veiculoPlaca").value("ABC1A23"))
                .andExpect(jsonPath("$.historico.length()").value(1))
                .andExpect(jsonPath("$.valorOrcamento").doesNotExist());
    }

    @Test
    void errosNaAbertura() throws Exception {
        postJson("/ordensDeServico", "{\"placa\":\"ZZZ9Z99\",\"tagChave\":\"A-1\"}").andExpect(status().isNotFound());
        postJson("/ordensDeServico", "{\"placa\":\"ABC1A23\"}").andExpect(status().isBadRequest());
    }

    @Test
    void tagEmUsoDa409() throws Exception {
        abrir("ABC1A23", "A-1");
        postJson("/ordensDeServico", "{\"placa\":\"DEF2B34\",\"tagChave\":\"A-1\"}").andExpect(status().isConflict());
    }

    @Test
    void consultaEFiltros() throws Exception {
        long id = abrir("ABC1A23", "A-1");
        abrir("DEF2B34", "A-2");
        String hoje = LocalDate.now().toString();

        mvc.perform(get("/ordensDeServico/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.historico[0].status").value("RECEBIDA"));
        mvc.perform(get("/ordensDeServico/999")).andExpect(status().isNotFound());

        mvc.perform(get("/ordensDeServico")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].historico").doesNotExist());
        mvc.perform(get("/ordensDeServico").param("placa", "abc1a23")).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/ordensDeServico").param("documentoCliente", "84673421027"))
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/ordensDeServico").param("status", "RECEBIDA").param("dataInicio", hoje).param("dataFim", hoje))
                .andExpect(jsonPath("$.totalElements").value(2));
        mvc.perform(get("/ordensDeServico").param("complexidade", "ALTA")).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/ordensDeServico").param("placa", " ").param("documentoCliente", ""))
                .andExpect(jsonPath("$.totalElements").value(2));
        mvc.perform(get("/ordensDeServico").param("status", "XPTO")).andExpect(status().isBadRequest());
    }

    @Test
    void semSagaCancelaDiretoEDevolve() throws Exception {
        long id = abrir("ABC1A23", "A-1");
        // OS sem saga; com saga o cancelamento passa pelas compensações (CompensacaoIntegracaoTest)
        jdbc.update("delete from os.saga_evento");
        jdbc.update("delete from os.saga");

        mvc.perform(post("/ordensDeServico/" + id + "/entregar")).andExpect(status().isUnprocessableContent());
        mvc.perform(post("/ordensDeServico/" + id + "/cancelar")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"))
                .andExpect(jsonPath("$.historico.length()").value(2));
        mvc.perform(post("/ordensDeServico/" + id + "/entregar")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DEVOLVIDO"))
                .andExpect(jsonPath("$.tagChave").doesNotExist())
                .andExpect(jsonPath("$.historico.length()").value(3));
        mvc.perform(post("/ordensDeServico/" + id + "/cancelar")).andExpect(status().isUnprocessableContent());
        mvc.perform(post("/ordensDeServico/999/cancelar")).andExpect(status().isNotFound());

        // a chave liberada pode ir para outra os
        abrir("ABC1A23", "A-1");
    }
}
