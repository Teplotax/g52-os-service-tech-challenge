package com.grupo52.os.dto.request;

import com.grupo52.os.domain.Modelo;
import com.grupo52.os.domain.Veiculo;
import com.grupo52.os.validation.Placa;
import com.grupo52.os.validation.SafeDto;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@SafeDto
public record UpdateVeiculoRequest(
        Long clienteId,
        Long modeloId,
        @Placa String placa,
        String cor,
        @Min(1900) @Max(2100) Integer ano) {

    public Veiculo toDomain(Long id) {
        return Veiculo.builder()
                .id(id)
                .clienteId(clienteId)
                .modelo(modeloId == null ? null : Modelo.builder().id(modeloId).build())
                .placa(placa == null ? null : placa.toUpperCase())
                .cor(cor)
                .ano(ano)
                .build();
    }
}
