package com.grupo52.os.domain;

import com.grupo52.os.domain.enums.TipoDocumento;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder(toBuilder = true)
@AllArgsConstructor
@NoArgsConstructor
public class Cliente {

    private Long id;
    private String nomeSocial;
    private String nome;
    private TipoDocumento tipoDocumento;
    private String documento;
    private String email;
    private String telefone;
    private Boolean contatoWhatsApp;
    private Endereco endereco;

    @Builder.Default
    private boolean ativo = true;

    // update parcial: o que veio nulo continua como está
    public Cliente mesclar(Cliente parcial) {
        return toBuilder()
                .nomeSocial(valor(parcial.nomeSocial, nomeSocial))
                .nome(valor(parcial.nome, nome))
                .tipoDocumento(valor(parcial.tipoDocumento, tipoDocumento))
                .documento(valor(parcial.documento, documento))
                .email(valor(parcial.email, email))
                .telefone(valor(parcial.telefone, telefone))
                .contatoWhatsApp(valor(parcial.contatoWhatsApp, contatoWhatsApp))
                .endereco(endereco == null ? parcial.endereco : endereco.mesclar(parcial.endereco))
                .build();
    }

    static <T> T valor(T novo, T atual) {
        return novo != null ? novo : atual;
    }
}
