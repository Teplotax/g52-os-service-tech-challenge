package com.grupo52.os.gateway.database.model;

import com.grupo52.os.domain.Cliente;
import com.grupo52.os.domain.enums.TipoDocumento;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "clientes")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClienteDatabase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nomeSocial;
    private String nome;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private TipoDocumento tipoDocumento;

    private String documento;
    private String email;
    private String telefone;
    private Boolean contatoWhatsApp;

    @Embedded
    private EnderecoDatabase endereco;

    private boolean ativo;

    public static ClienteDatabase fromDomain(Cliente c) {
        return ClienteDatabase.builder()
                .id(c.getId())
                .nomeSocial(c.getNomeSocial())
                .nome(c.getNome())
                .tipoDocumento(c.getTipoDocumento())
                .documento(c.getDocumento())
                .email(c.getEmail())
                .telefone(c.getTelefone())
                .contatoWhatsApp(c.getContatoWhatsApp())
                .endereco(EnderecoDatabase.fromDomain(c.getEndereco()))
                .ativo(c.isAtivo())
                .build();
    }

    public Cliente toDomain() {
        return Cliente.builder()
                .id(id)
                .nomeSocial(nomeSocial)
                .nome(nome)
                .tipoDocumento(tipoDocumento)
                .documento(documento)
                .email(email)
                .telefone(telefone)
                .contatoWhatsApp(contatoWhatsApp)
                .endereco(endereco == null ? null : endereco.toDomain())
                .ativo(ativo)
                .build();
    }
}
