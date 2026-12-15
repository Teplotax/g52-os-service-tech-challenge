package com.grupo52.os.gateway.database.repository;

import com.grupo52.os.gateway.database.model.SagaDatabase;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SagaRepository extends JpaRepository<SagaDatabase, UUID> {

    @EntityGraph(attributePaths = "eventos")
    Optional<SagaDatabase> findByOsId(Long osId);
}
