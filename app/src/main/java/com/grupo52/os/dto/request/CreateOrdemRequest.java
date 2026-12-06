package com.grupo52.os.dto.request;

import com.grupo52.os.validation.Placa;
import com.grupo52.os.validation.SafeDto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// os serviços saem do diagnóstico no execution, aqui só a recepção do veículo
@SafeDto
public record CreateOrdemRequest(
        @NotBlank @Placa String placa,
        @Size(max = 2000) String sintomas,
        @NotBlank(message = "tagChave é obrigatória") @Size(max = 50) String tagChave) {
}
