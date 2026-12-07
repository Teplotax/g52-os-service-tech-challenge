package com.grupo52.os.dto.request;

import com.grupo52.os.domain.Endereco;
import com.grupo52.os.validation.SafeDto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@SafeDto
public record EnderecoRequest(
        @NotBlank String logradouro,
        @NotBlank String numero,
        String complemento,
        @NotBlank String bairro,
        @NotBlank String cidade,
        @NotBlank @Pattern(regexp = "[A-Z]{2}", message = "UF deve conter 2 letras maiúsculas") String uf,
        @NotBlank @Pattern(regexp = "\\d{8}", message = "CEP deve conter exatamente 8 dígitos numéricos (ex: 12345678)") String cep) {

    public Endereco toDomain() {
        return new Endereco(logradouro, numero, complemento, bairro, cidade, uf, cep);
    }
}
