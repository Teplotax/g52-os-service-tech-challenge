package com.grupo52.os.dto.request;

import com.grupo52.os.domain.Cliente;
import com.grupo52.os.domain.enums.TipoDocumento;
import com.grupo52.os.validation.DocumentoPorTipo;
import com.grupo52.os.validation.DocumentoTipado;
import com.grupo52.os.validation.SafeDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;

// só os campos enviados mudam
@SafeDto
@DocumentoPorTipo
public record UpdateClienteRequest(
        String nomeSocial,
        String nome,
        @Pattern(regexp = "CPF|CNPJ", message = "deve ser 'CPF' ou 'CNPJ'") String tipoDocumento,
        @Pattern(regexp = "^\\d{11}|\\d{14}$", message = "deve conter 11 ou 14 dígitos numéricos, sem caracteres especiais") String documento,
        @Email(message = "deve ser um email válido") String email,
        @Pattern(regexp = "^\\d{11}$", message = "deve conter exatamente 11 dígitos numéricos (ex: 11999999999)") String telefone,
        Boolean contatoWhatsApp,
        @Valid UpdateEnderecoRequest endereco) implements DocumentoTipado {

    public Cliente toDomain(Long id) {
        return Cliente.builder()
                .id(id)
                .nomeSocial(nomeSocial)
                .nome(nome)
                .tipoDocumento(tipoDocumento == null ? null : TipoDocumento.valueOf(tipoDocumento))
                .documento(documento)
                .email(email)
                .telefone(telefone)
                .contatoWhatsApp(contatoWhatsApp)
                .endereco(endereco == null ? null : endereco.toDomain())
                .build();
    }
}
