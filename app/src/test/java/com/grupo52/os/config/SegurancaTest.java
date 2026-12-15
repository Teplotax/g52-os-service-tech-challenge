package com.grupo52.os.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"app.security.enabled=true", "app.security.jwt.jwk-set-uri=http://localhost/jwks"})
@AutoConfigureMockMvc
@Transactional
class SegurancaTest {

    private static final String CPF_MARIA = "55563271064";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static RequestPostProcessor admin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private static RequestPostProcessor cliente(String cpf) {
        return jwt().jwt(j -> {
            if (cpf != null) j.claim("cpf", cpf);
        }).authorities(new SimpleGrantedAuthority("ROLE_CLIENTE"));
    }

    @Test
    void semTokenDa401MasInfoEHealthSaoPublicos() throws Exception {
        mvc.perform(get("/clientes")).andExpect(status().isUnauthorized());
        mvc.perform(get("/os/info")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void adminAcessaTudo() throws Exception {
        mvc.perform(get("/clientes").with(admin())).andExpect(status().isOk());
        mvc.perform(get("/clientes/documento/84673421027").with(admin())).andExpect(status().isOk());
    }

    @Test
    void clienteSoVeOProprioCadastro() throws Exception {
        mvc.perform(get("/clientes").with(cliente(CPF_MARIA))).andExpect(status().isForbidden());
        mvc.perform(get("/clientes/documento/" + CPF_MARIA).with(cliente(CPF_MARIA))).andExpect(status().isOk());
        mvc.perform(get("/clientes/documento/" + CPF_MARIA + "/veiculos").with(cliente(CPF_MARIA))).andExpect(status().isOk());
        mvc.perform(get("/clientes/documento/84673421027").with(cliente(CPF_MARIA))).andExpect(status().isNotFound());
        mvc.perform(get("/clientes/documento/" + CPF_MARIA).with(cliente(null))).andExpect(status().isNotFound());
    }

    @Test
    void clienteSoVeAsPropriasOs() throws Exception {
        mvc.perform(post("/ordensDeServico").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"placa\":\"DEF2B34\",\"tagChave\":\"S-1\"}")).andExpect(status().isCreated());
        mvc.perform(post("/ordensDeServico").with(cliente(CPF_MARIA)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"placa\":\"ABC1A23\",\"tagChave\":\"S-2\"}")).andExpect(status().isForbidden());

        // filtro de documento de outro cliente é ignorado
        mvc.perform(get("/ordensDeServico").param("documentoCliente", "84673421027").with(cliente(CPF_MARIA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/ordensDeServico").with(cliente("84673421027")))
                .andExpect(jsonPath("$.totalElements").value(1));

        String id = mvc.perform(get("/ordensDeServico").with(admin())).andReturn().getResponse()
                .getContentAsString().replaceAll(".*?\"id\":(\\d+).*", "$1");
        mvc.perform(get("/ordensDeServico/" + id).with(cliente(CPF_MARIA))).andExpect(status().isNotFound());
        mvc.perform(get("/ordensDeServico/" + id).with(cliente("84673421027"))).andExpect(status().isOk());
        // a saga é só da equipe, nem o dono da OS vê
        mvc.perform(get("/ordensDeServico/" + id + "/saga").with(cliente("84673421027"))).andExpect(status().isForbidden());
        mvc.perform(get("/ordensDeServico/" + id + "/saga").with(admin())).andExpect(status().isOk());
    }
}
