package com.grupo52.os.dto.response;

import com.grupo52.os.domain.Modelo;

public record ModeloResponse(Long id, String nome) {

    public static ModeloResponse fromDomain(Modelo m) {
        return new ModeloResponse(m.getId(), m.getNome());
    }
}
