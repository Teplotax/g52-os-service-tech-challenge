package com.grupo52.os.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Endereco {
    private String logradouro;
    private String numero;
    private String complemento;
    private String bairro;
    private String cidade;
    private String uf;
    private String cep;

    public Endereco mesclar(Endereco parcial) {
        if (parcial == null) return this;
        return new Endereco(Cliente.valor(parcial.logradouro, logradouro), Cliente.valor(parcial.numero, numero),
                Cliente.valor(parcial.complemento, complemento), Cliente.valor(parcial.bairro, bairro),
                Cliente.valor(parcial.cidade, cidade), Cliente.valor(parcial.uf, uf), Cliente.valor(parcial.cep, cep));
    }
}
