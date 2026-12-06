package com.grupo52.os.dto.evento;

public record ClienteRemovido(Long clienteId, String documento) {

    public static final String TIPO = "ClienteRemovido";
}
