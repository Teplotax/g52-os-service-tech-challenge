package com.grupo52.os.gateway.database.model;

import com.grupo52.os.domain.Saga;
import com.grupo52.os.domain.enums.EstadoSaga;
import com.grupo52.os.domain.enums.PassoSaga;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "saga")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SagaDatabase {

    @Id
    private UUID id;

    private Long osId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private EstadoSaga estado;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private PassoSaga passoAtual;

    private LocalDateTime prazo;
    private String compensacoesPendentes;
    private String motivo;
    private String correlationId;
    private LocalDateTime criadoEm;
    private LocalDateTime atualizadoEm;

    // lock otimista: duas respostas da mesma saga ao mesmo tempo, uma volta para a fila
    @Version
    private Long versao;

    @OneToMany(mappedBy = "saga", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ocorridoEm, id")
    @Builder.Default
    private List<SagaEventoDatabase> eventos = new ArrayList<>();

    public static SagaDatabase fromDomain(Saga s) {
        SagaDatabase entity = SagaDatabase.builder()
                .id(s.getId())
                .osId(s.getOsId())
                .correlationId(s.getCorrelationId())
                .criadoEm(s.getCriadoEm())
                .build();
        entity.atualizar(s);
        return entity;
    }

    public void atualizar(Saga s) {
        estado = s.getEstado();
        passoAtual = s.getPassoAtual();
        prazo = s.getPrazo();
        compensacoesPendentes = s.getCompensacoesPendentes();
        motivo = s.getMotivo();
        atualizadoEm = s.getAtualizadoEm();
        s.getEventos().stream()
                .filter(e -> e.getId() == null)
                .forEach(e -> eventos.add(SagaEventoDatabase.fromDomain(e, this)));
    }

    public Saga toDomain() {
        return Saga.builder()
                .id(id)
                .osId(osId)
                .estado(estado)
                .passoAtual(passoAtual)
                .prazo(prazo)
                .compensacoesPendentes(compensacoesPendentes)
                .motivo(motivo)
                .correlationId(correlationId)
                .criadoEm(criadoEm)
                .atualizadoEm(atualizadoEm)
                .versao(versao)
                .eventos(new ArrayList<>(eventos.stream().map(SagaEventoDatabase::toDomain).toList()))
                .build();
    }
}
