package com.grupo52.os.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Veiculo {
    private Long id;
    private String placa;
    private String cor;
    private Integer ano;
    private Modelo modelo;
    private Long clienteId;

    public Veiculo mesclar(Veiculo parcial) {
        return new Veiculo(id, Cliente.valor(parcial.placa, placa), Cliente.valor(parcial.cor, cor),
                Cliente.valor(parcial.ano, ano), Cliente.valor(parcial.modelo, modelo),
                Cliente.valor(parcial.clienteId, clienteId));
    }
}
