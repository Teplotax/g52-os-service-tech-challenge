package com.grupo52.os.gateway.database.model;

import com.grupo52.os.domain.Veiculo;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "veiculo")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VeiculoDatabase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String placa;
    private String cor;
    private Integer ano;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "modelo_id", nullable = false)
    private ModeloDatabase modelo;

    @Column(name = "cliente_id", nullable = false)
    private Long clienteId;

    public static VeiculoDatabase fromDomain(Veiculo v, ModeloDatabase modelo) {
        return VeiculoDatabase.builder()
                .id(v.getId())
                .placa(v.getPlaca())
                .cor(v.getCor())
                .ano(v.getAno())
                .modelo(modelo)
                .clienteId(v.getClienteId())
                .build();
    }

    public Veiculo toDomain() {
        return new Veiculo(id, placa, cor, ano, modelo.toDomain(), clienteId);
    }
}
