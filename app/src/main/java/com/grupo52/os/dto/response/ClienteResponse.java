package com.grupo52.os.dto.response;

import com.grupo52.os.domain.Cliente;

public record ClienteResponse(Long id, String nomeSocial, String nome, String tipoDocumento, String documento,
                              String email, String telefone, Boolean contatoWhatsApp, EnderecoResponse endereco) {

    public static ClienteResponse fromDomain(Cliente c) {
        return new ClienteResponse(c.getId(), c.getNomeSocial(), c.getNome(), c.getTipoDocumento().name(),
                c.getDocumento(), c.getEmail(), c.getTelefone(), c.getContatoWhatsApp(),
                EnderecoResponse.fromDomain(c.getEndereco()));
    }
}
