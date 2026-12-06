package com.grupo52.os.gateway.database.model;

import com.grupo52.os.domain.Endereco;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class EnderecoDatabase {
    private String logradouro;
    private String numero;
    private String complemento;
    private String bairro;
    private String cidade;
    private String uf;
    private String cep;

    public static EnderecoDatabase fromDomain(Endereco e) {
        return e == null ? null
                : new EnderecoDatabase(e.getLogradouro(), e.getNumero(), e.getComplemento(), e.getBairro(),
                e.getCidade(), e.getUf(), e.getCep());
    }

    public Endereco toDomain() {
        return new Endereco(logradouro, numero, complemento, bairro, cidade, uf, cep);
    }
}
