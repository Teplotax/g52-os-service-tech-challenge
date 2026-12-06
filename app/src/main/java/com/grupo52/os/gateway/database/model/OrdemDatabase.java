package com.grupo52.os.gateway.database.model;

import com.grupo52.os.domain.Ordem;
import com.grupo52.os.domain.enums.Complexidade;
import com.grupo52.os.domain.enums.Status;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ordens_de_servico")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrdemDatabase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private Status status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id", nullable = false)
    private ClienteDatabase cliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "veiculo_id", nullable = false)
    private VeiculoDatabase veiculo;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private Complexidade complexidade;

    private String sintomas;
    private String tagChave;
    private BigDecimal valorOrcamento;
    private BigDecimal valorAprovado;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime criadaEm;

    @OneToMany(mappedBy = "ordemDeServico", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt, id")
    @Builder.Default
    private List<StatusChangeDatabase> historico = new ArrayList<>();

    public static OrdemDatabase fromDomain(Ordem os, ClienteDatabase cliente, VeiculoDatabase veiculo) {
        OrdemDatabase entity = OrdemDatabase.builder()
                .id(os.getId())
                .cliente(cliente)
                .veiculo(veiculo)
                .sintomas(os.getSintomas())
                .criadaEm(os.getCriadaEm())
                .build();
        entity.atualizar(os);
        return entity;
    }

    // só os campos que mudam depois da abertura; histórico novo vem sem id
    public void atualizar(Ordem os) {
        status = os.getStatus();
        complexidade = os.getComplexidade();
        tagChave = os.getTagChave();
        valorOrcamento = os.getValorOrcamento();
        valorAprovado = os.getValorAprovado();
        os.getHistorico().stream()
                .filter(s -> s.getId() == null)
                .forEach(s -> historico.add(StatusChangeDatabase.fromDomain(s, this)));
    }

    public Ordem toDomain(boolean comHistorico) {
        return Ordem.builder()
                .id(id)
                .status(status)
                .cliente(cliente.toDomain())
                .veiculo(veiculo.toDomain())
                .complexidade(complexidade)
                .sintomas(sintomas)
                .tagChave(tagChave)
                .valorOrcamento(valorOrcamento)
                .valorAprovado(valorAprovado)
                .criadaEm(criadaEm)
                .historico(comHistorico
                        ? new ArrayList<>(historico.stream().map(StatusChangeDatabase::toDomain).toList())
                        : new ArrayList<>())
                .build();
    }
}
