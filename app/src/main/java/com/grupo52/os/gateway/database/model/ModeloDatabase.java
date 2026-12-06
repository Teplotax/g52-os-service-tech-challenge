package com.grupo52.os.gateway.database.model;

import com.grupo52.os.domain.Modelo;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "modelo")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ModeloDatabase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "marca_id", nullable = false)
    private MarcaDatabase marca;

    public Modelo toDomain() {
        return new Modelo(id, nome, marca.toDomain());
    }
}
