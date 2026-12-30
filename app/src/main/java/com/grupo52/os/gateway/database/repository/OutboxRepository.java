package com.grupo52.os.gateway.database.repository;

import com.grupo52.os.gateway.database.model.OutboxDatabase;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface OutboxRepository extends JpaRepository<OutboxDatabase, UUID> {

    // skip locked: com mais de uma réplica cada pod pega um lote diferente
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
    @Query("select o from OutboxDatabase o where o.enviadoEm is null and o.proximaTentativa <= :agora order by o.criadoEm")
    List<OutboxDatabase> pendentes(LocalDateTime agora, Limit limit);

    @Modifying
    @Query("delete from OutboxDatabase o where o.enviadoEm is not null and o.enviadoEm < :limite")
    int apagarEnviadasAntesDe(LocalDateTime limite);
}
