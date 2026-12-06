package com.grupo52.os.gateway.database.model;

import com.grupo52.os.domain.StatusChange;
import com.grupo52.os.domain.enums.Status;
import com.grupo52.os.observability.StatusChangeListener;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "status_changes")
@EntityListeners(StatusChangeListener.class)
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class StatusChangeDatabase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ordem_de_servico_id", nullable = false)
    private OrdemDatabase ordemDeServico;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private Status status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public static StatusChangeDatabase fromDomain(StatusChange s, OrdemDatabase os) {
        return new StatusChangeDatabase(s.getId(), os, s.getStatus(), s.getCreatedAt());
    }

    public StatusChange toDomain() {
        return new StatusChange(id, status, createdAt);
    }
}
