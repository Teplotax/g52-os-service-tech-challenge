package com.grupo52.os.dto.request;

import com.grupo52.os.domain.Cliente;
import com.grupo52.os.domain.enums.TipoDocumento;
import com.grupo52.os.validation.DocumentoPorTipo;
import com.grupo52.os.validation.DocumentoTipado;
import com.grupo52.os.validation.SafeDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

@SafeDto
@DocumentoPorTipo
public record CreateClienteRequest(
        String nomeSocial,
        @NotBlank String nome,
        @NotBlank @Pattern(regexp = "CPF|CNPJ", message = "deve ser 'CPF' ou 'CNPJ'") String tipoDocumento,
        @NotBlank @Pattern(regexp = "^\\d{11}|\\d{14}$", message = "deve conter 11 ou 14 dígitos numéricos, sem caracteres especiais") String documento,
        @NotBlank @Email(message = "deve ser um email válido") String email,
        @NotBlank @Pattern(regexp = "^\\d{11}$", message = "deve conter exatamente 11 dígitos numéricos (ex: 11999999999)") String telefone,
        @NotNull Boolean contatoWhatsApp,
        @NotNull @Valid EnderecoRequest endereco) implements DocumentoTipado {

    public Cliente toDomain() {
        return Cliente.builder()
                .nomeSocial(nomeSocial == null || nomeSocial.isBlank() ? nome : nomeSocial)
                .nome(nome)
                .tipoDocumento(TipoDocumento.valueOf(tipoDocumento))
                .documento(documento)
                .email(email)
                .telefone(telefone)
                .contatoWhatsApp(contatoWhatsApp)
                .endereco(endereco.toDomain())
                .build();
    }
}
