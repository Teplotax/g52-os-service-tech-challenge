package com.grupo52.os.integracao;

import com.grupo52.os.gateway.database.model.OutboxDatabase;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ClienteIntegracaoTest extends IntegracaoBase {

    @Test
    void criaClienteEPublicaNaOutbox() throws Exception {
        postJson("/clientes", cliente("12345678909"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.containsString("/clientes/")))
                .andExpect(header().exists("x-correlationid"))
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.nomeSocial").value("Ana Souza"))
                .andExpect(jsonPath("$.endereco.cep").value("89010000"));

        List<OutboxDatabase> novas = outboxNovas();
        assertThat(novas).hasSize(1);
        assertThat(novas.getFirst().getDestino()).isEqualTo("auth");
        assertThat(novas.getFirst().getTipo()).isEqualTo("ClienteAtualizado");
        assertThat(novas.getFirst().getCorpo())
                .contains("\"type\":\"ClienteAtualizado\"", "\"producer\":\"os-service\"",
                        "\"documento\":\"12345678909\"", "\"ativo\":true", "\"correlationId\"");
    }

    @Test
    void documentoRepetidoDa409() throws Exception {
        postJson("/clientes", cliente("55563271064")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Documento já cadastrado"));
    }

    @Test
    void corpoInvalidoDa400() throws Exception {
        postJson("/clientes", cliente("12345678900")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messages", notNullValue()));
        postJson("/clientes", "{").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Corpo da requisição inválido"));
        postJson("/clientes", cliente("12345678909").replace("Ana Souza", "<script>x</script>"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void consultas() throws Exception {
        mvc.perform(get("/clientes/1")).andExpect(status().isOk()).andExpect(jsonPath("$.documento").value("55563271064"));
        mvc.perform(get("/clientes/999")).andExpect(status().isNotFound());
        mvc.perform(get("/clientes/abc")).andExpect(status().isBadRequest());
        mvc.perform(get("/clientes").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(4));
        mvc.perform(get("/clientes/documento/72781890000127")).andExpect(status().isOk())
                .andExpect(jsonPath("$.tipoDocumento").value("CNPJ"));
        mvc.perform(get("/clientes/documento/12345678909")).andExpect(status().isNotFound());
        mvc.perform(get("/clientes/documento/123")).andExpect(status().isBadRequest());
        mvc.perform(get("/clientes/documento/55563271064/veiculos")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].placa").value("ABC1A23"))
                .andExpect(jsonPath("$[0].marca", notNullValue()));
        mvc.perform(get("/clientes/2/veiculos")).andExpect(status().isOk()).andExpect(jsonPath("$[0].placa").value("DEF2B34"));
        mvc.perform(get("/clientes/999/veiculos")).andExpect(status().isNotFound());
        mvc.perform(get("/rota/que/nao/existe")).andExpect(status().isNotFound());
    }

    @Test
    void atualizaParcialSemTrocarDocumento() throws Exception {
        putJson("/clientes/3", "{\"email\":\"novo@email.com\",\"endereco\":{\"cidade\":\"Joinville\"}}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("novo@email.com"))
                .andExpect(jsonPath("$.nome").value("João Silva"))
                .andExpect(jsonPath("$.endereco.cidade").value("Joinville"))
                .andExpect(jsonPath("$.endereco.logradouro").value("Rua das Flores"));

        assertThat(outboxNovas()).extracting(OutboxDatabase::getTipo).containsExactly("ClienteAtualizado");
    }

    @Test
    void trocaDeDocumentoRemoveOAntigoDaProjecao() throws Exception {
        putJson("/clientes/3", "{\"tipoDocumento\":\"CPF\",\"documento\":\"98765432100\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documento").value("98765432100"));

        List<OutboxDatabase> novas = outboxNovas();
        assertThat(novas).extracting(OutboxDatabase::getTipo).containsExactly("ClienteRemovido", "ClienteAtualizado");
        assertThat(novas.getFirst().getCorpo()).contains("93364249040");
    }

    @Test
    void trocaParaDocumentoDeOutroClienteDa409() throws Exception {
        putJson("/clientes/3", "{\"tipoDocumento\":\"CPF\",\"documento\":\"55563271064\"}").andExpect(status().isConflict());
    }

    @Test
    void documentoSemTipoDa400() throws Exception {
        putJson("/clientes/3", "{\"documento\":\"98765432100\"}").andExpect(status().isBadRequest());
    }

    @Test
    void atualizarInexistenteDa404() throws Exception {
        putJson("/clientes/999", "{\"nome\":\"X\"}").andExpect(status().isNotFound());
    }

    @Test
    void removeClienteSemOsJuntoComOsVeiculos() throws Exception {
        mvc.perform(delete("/clientes/4")).andExpect(status().isNoContent());
        mvc.perform(get("/clientes/4")).andExpect(status().isNotFound());
        mvc.perform(get("/veiculos/placa/JKL4D56")).andExpect(status().isNotFound());
        assertThat(outboxNovas()).extracting(OutboxDatabase::getTipo).containsExactly("ClienteRemovido");
    }

    @Test
    void clienteComOsNaoPodeSerRemovido() throws Exception {
        postJson("/ordensDeServico", "{\"placa\":\"GHI3C45\",\"tagChave\":\"T-1\"}").andExpect(status().isCreated());
        mvc.perform(delete("/clientes/3")).andExpect(status().isConflict());
        mvc.perform(delete("/clientes/999")).andExpect(status().isNotFound());
    }
}
