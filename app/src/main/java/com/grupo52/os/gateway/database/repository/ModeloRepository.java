package com.grupo52.os.gateway.database.repository;

import com.grupo52.os.gateway.database.model.ModeloDatabase;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ModeloRepository extends JpaRepository<ModeloDatabase, Long> {

    List<ModeloDatabase> findByMarcaId(Long marcaId, Sort sort);

    @EntityGraph(attributePaths = "marca")
    Optional<ModeloDatabase> findWithMarcaById(Long id);
}
