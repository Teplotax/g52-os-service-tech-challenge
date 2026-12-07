package com.grupo52.os.integracao;

import com.grupo52.os.gateway.database.model.OutboxDatabase;
import com.grupo52.os.gateway.database.repository.OutboxRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

// h2 com as migrations reais; cada teste volta o banco no fim
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
abstract class IntegracaoBase {

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected OutboxRepository outboxRepository;

    protected ResultActions postJson(String url, String corpo) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    protected ResultActions putJson(String url, String corpo) throws Exception {
        return mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    // ignora as 4 linhas do seed
    protected List<OutboxDatabase> outboxNovas() {
        return outboxRepository.findAll().stream()
                .filter(o -> !o.getId().toString().startsWith("7f1d2c8e-5a1b-4c3a-9b7e-"))
                .sorted((a, b) -> a.getCriadoEm().compareTo(b.getCriadoEm()))
                .toList();
    }

    protected static String cliente(String documento) {
        return """
                {"nome":"Ana Souza","tipoDocumento":"CPF","documento":"%s","email":"ana@email.com",
                 "telefone":"11999990000","contatoWhatsApp":true,
                 "endereco":{"logradouro":"Rua A","numero":"10","bairro":"Centro","cidade":"Blumenau","uf":"SC","cep":"89010000"}}
                """.formatted(documento);
    }
}
