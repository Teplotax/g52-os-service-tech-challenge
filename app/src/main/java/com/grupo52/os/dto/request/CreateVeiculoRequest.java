package com.grupo52.os.dto.request;

import com.grupo52.os.domain.Modelo;
import com.grupo52.os.domain.Veiculo;
import com.grupo52.os.validation.Placa;
import com.grupo52.os.validation.SafeDto;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@SafeDto
public record CreateVeiculoRequest(
        @NotNull Long clienteId,
        @NotNull Long modeloId,
        @NotBlank @Placa String placa,
        @NotBlank String cor,
        @NotNull @Min(1900) @Max(2100) Integer ano) {

    public Veiculo toDomain() {
        return Veiculo.builder()
                .clienteId(clienteId)
                .modelo(Modelo.builder().id(modeloId).build())
                .placa(placa.toUpperCase())
                .cor(cor)
                .ano(ano)
                .build();
    }
}
