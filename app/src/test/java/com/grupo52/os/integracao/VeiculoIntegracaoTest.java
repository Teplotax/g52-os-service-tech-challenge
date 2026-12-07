package com.grupo52.os.integracao;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class VeiculoIntegracaoTest extends IntegracaoBase {

    private static String veiculo(long clienteId, long modeloId, String placa) {
        return "{\"clienteId\":%d,\"modeloId\":%d,\"placa\":\"%s\",\"cor\":\"Azul\",\"ano\":2022}"
                .formatted(clienteId, modeloId, placa);
    }

    @Test
    void criaEConsulta() throws Exception {
        postJson("/veiculos", veiculo(1, 2, "xyz1a23"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.placa").value("XYZ1A23"))
                .andExpect(jsonPath("$.modeloId").value(2))
                .andExpect(jsonPath("$.marca").exists());

        mvc.perform(get("/veiculos/placa/xyz1a23")).andExpect(status().isOk()).andExpect(jsonPath("$.clienteId").value(1));
        mvc.perform(get("/veiculos/1")).andExpect(status().isOk()).andExpect(jsonPath("$.placa").value("ABC1A23"));
        mvc.perform(get("/veiculos/999")).andExpect(status().isNotFound());
        mvc.perform(get("/veiculos").param("size", "10")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(5));
    }

    @Test
    void erros() throws Exception {
        postJson("/veiculos", veiculo(999, 2, "XYZ1A23")).andExpect(status().isNotFound());
        postJson("/veiculos", veiculo(1, 2, "ABC1A23")).andExpect(status().isConflict());
        postJson("/veiculos", veiculo(1, 2, "12345")).andExpect(status().isBadRequest());
    }

    @Test
    void modeloInexistenteDa404() throws Exception {
        postJson("/veiculos", veiculo(1, 9999, "XYZ1A23")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Modelo não encontrado"));
    }

    @Test
    void atualiza() throws Exception {
        putJson("/veiculos/1", "{\"cor\":\"Verde\",\"placa\":\"NEW1A23\",\"clienteId\":2,\"modeloId\":3}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cor").value("Verde"))
                .andExpect(jsonPath("$.placa").value("NEW1A23"))
                .andExpect(jsonPath("$.clienteId").value(2))
                .andExpect(jsonPath("$.modeloId").value(3));
        putJson("/veiculos/2", "{\"ano\":2018}").andExpect(status().isOk()).andExpect(jsonPath("$.ano").value(2018));
    }

    @Test
    void atualizaComConflitos() throws Exception {
        putJson("/veiculos/1", "{\"placa\":\"DEF2B34\"}").andExpect(status().isConflict());
    }

    @Test
    void atualizaParaClienteInexistente() throws Exception {
        putJson("/veiculos/1", "{\"clienteId\":999}").andExpect(status().isNotFound());
        putJson("/veiculos/999", "{\"cor\":\"X\"}").andExpect(status().isNotFound());
    }

    @Test
    void remove() throws Exception {
        mvc.perform(delete("/veiculos/2")).andExpect(status().isNoContent());
        mvc.perform(delete("/veiculos/2")).andExpect(status().isNotFound());
    }

    @Test
    void veiculoComOsNaoPodeSerRemovido() throws Exception {
        postJson("/ordensDeServico", "{\"placa\":\"ABC1A23\",\"tagChave\":\"T-2\"}").andExpect(status().isCreated());
        mvc.perform(delete("/veiculos/1")).andExpect(status().isConflict());
    }
}
