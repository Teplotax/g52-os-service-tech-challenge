package com.grupo52.os.dto.response;

import com.grupo52.os.domain.Veiculo;

public record VeiculoResponse(Long id, Long clienteId, String placa, String marca, Long modeloId, String modelo,
                              String cor, Integer ano) {

    public static VeiculoResponse fromDomain(Veiculo v) {
        return new VeiculoResponse(v.getId(), v.getClienteId(), v.getPlaca(), v.getModelo().getMarca().getNome(),
                v.getModelo().getId(), v.getModelo().getNome(), v.getCor(), v.getAno());
    }
}
