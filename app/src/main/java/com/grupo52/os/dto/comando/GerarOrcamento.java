package com.grupo52.os.dto.comando;

import com.grupo52.os.domain.Cliente;
import com.grupo52.os.domain.Ordem;
import com.grupo52.os.domain.Veiculo;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;

// cliente e veículo copiados do cadastro; serviços e preço da hora repassados do DiagnosticoConcluido
public record GerarOrcamento(ClienteCopia cliente, VeiculoCopia veiculo, JsonNode servicos, BigDecimal precoHora) {

    public static final String TIPO = "GerarOrcamento";

    public record ClienteCopia(String nome, String email, String documento) {}

    public record VeiculoCopia(String placa, String modelo, Integer ano) {}

    public static GerarOrcamento of(Ordem os, JsonNode servicos, BigDecimal precoHora) {
        Cliente c = os.getCliente();
        Veiculo v = os.getVeiculo();
        String nome = c.getNomeSocial() != null && !c.getNomeSocial().isBlank() ? c.getNomeSocial() : c.getNome();
        String modelo = v.getModelo() == null ? null : v.getModelo().getNome();
        return new GerarOrcamento(new ClienteCopia(nome, c.getEmail(), c.getDocumento()),
                new VeiculoCopia(v.getPlaca(), modelo, v.getAno()), servicos, precoHora);
    }
}
