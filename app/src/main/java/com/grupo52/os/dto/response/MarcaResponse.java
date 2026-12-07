package com.grupo52.os.dto.response;

import com.grupo52.os.domain.Marca;

public record MarcaResponse(Long id, String nome) {

    public static MarcaResponse fromDomain(Marca m) {
        return new MarcaResponse(m.getId(), m.getNome());
    }
}
