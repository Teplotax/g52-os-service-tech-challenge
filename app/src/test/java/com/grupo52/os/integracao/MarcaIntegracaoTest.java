package com.grupo52.os.integracao;

import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.greaterThan;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MarcaIntegracaoTest extends IntegracaoBase {

    @Test
    void listaMarcasEModelos() throws Exception {
        mvc.perform(get("/marcas")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(10));
        mvc.perform(get("/marcas/1/modelos")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThan(0)))
                .andExpect(jsonPath("$[0].nome").exists());
        mvc.perform(get("/marcas/999/modelos")).andExpect(status().isNotFound());
    }
}
