package com.grupo52.os.gateway.database.model;

import com.grupo52.os.domain.SagaEvento;
import com.grupo52.os.domain.enums.TipoEventoSaga;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "saga_evento")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class SagaEventoDatabase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "saga_id", nullable = false)
    private SagaDatabase saga;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private TipoEventoSaga tipo;

    private String mensagem;
    private UUID messageId;
    private String payload;

    @Column(nullable = false, updatable = false)
    private LocalDateTime ocorridoEm;

    public static SagaEventoDatabase fromDomain(SagaEvento e, SagaDatabase saga) {
        return new SagaEventoDatabase(e.getId(), saga, e.getTipo(), e.getMensagem(), e.getMessageId(), e.getPayload(), e.getOcorridoEm());
    }

    public SagaEvento toDomain() {
        return new SagaEvento(id, tipo, mensagem, messageId, payload, ocorridoEm);
    }
}
