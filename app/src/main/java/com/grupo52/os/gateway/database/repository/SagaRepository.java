package com.grupo52.os.gateway.database.repository;

import com.grupo52.os.gateway.database.model.SagaDatabase;
import com.grupo52.os.domain.enums.EstadoSaga;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SagaRepository extends JpaRepository<SagaDatabase, UUID> {

    @EntityGraph(attributePaths = "eventos")
    Optional<SagaDatabase> findByOsId(Long osId);

    // skip locked: com mais de uma réplica cada pod trata sagas diferentes
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
    @Query("select s from SagaDatabase s where s.estado in :estados and s.prazo <= :agora order by s.prazo")
    List<SagaDatabase> vencidas(Collection<EstadoSaga> estados, LocalDateTime agora, Limit limit);
}
