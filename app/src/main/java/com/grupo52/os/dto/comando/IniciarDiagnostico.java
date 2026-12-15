package com.grupo52.os.dto.comando;

import com.grupo52.os.domain.Ordem;
import com.grupo52.os.domain.Veiculo;

// payload do comando para o Execution (docs/arquitetura/mensagens.md)
public record IniciarDiagnostico(VeiculoCopia veiculo, String observacoes) {

    public static final String TIPO = "IniciarDiagnostico";

    public record VeiculoCopia(String placa, Long modeloId, String modelo, Integer ano) {}

    public static IniciarDiagnostico of(Ordem os) {
        Veiculo v = os.getVeiculo();
        Long modeloId = v.getModelo() == null ? null : v.getModelo().getId();
        String modelo = v.getModelo() == null ? null : v.getModelo().getNome();
        return new IniciarDiagnostico(new VeiculoCopia(v.getPlaca(), modeloId, modelo, v.getAno()), os.getSintomas());
    }
}
