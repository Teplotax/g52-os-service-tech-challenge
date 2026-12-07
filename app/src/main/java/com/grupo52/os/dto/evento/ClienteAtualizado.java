package com.grupo52.os.dto.evento;

import com.grupo52.os.domain.Cliente;

public record ClienteAtualizado(Long clienteId, String documento, String tipoDocumento, boolean ativo) {

    public static final String TIPO = "ClienteAtualizado";

    public static ClienteAtualizado of(Cliente c) {
        return new ClienteAtualizado(c.getId(), c.getDocumento(), c.getTipoDocumento().name(), c.isAtivo());
    }
}
