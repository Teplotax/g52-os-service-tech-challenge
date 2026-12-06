package com.grupo52.os.gateway.database.model;

import com.grupo52.os.domain.Marca;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "marca")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class MarcaDatabase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;

    public Marca toDomain() {
        return new Marca(id, nome);
    }
}
