package com.grupo52.os.dto.response;

import com.grupo52.os.domain.Endereco;

public record EnderecoResponse(String logradouro, String numero, String complemento, String bairro,
                               String cidade, String uf, String cep) {

    public static EnderecoResponse fromDomain(Endereco e) {
        return e == null ? null
                : new EnderecoResponse(e.getLogradouro(), e.getNumero(), e.getComplemento(), e.getBairro(),
                e.getCidade(), e.getUf(), e.getCep());
    }
}
