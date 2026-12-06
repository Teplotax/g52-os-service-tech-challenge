package com.grupo52.os.gateway.database.repository;

import com.grupo52.os.gateway.database.model.VeiculoDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VeiculoRepository extends JpaRepository<VeiculoDatabase, Long> {

    @EntityGraph(attributePaths = {"modelo", "modelo.marca"})
    Optional<VeiculoDatabase> findWithModeloById(Long id);

    @EntityGraph(attributePaths = {"modelo", "modelo.marca"})
    Optional<VeiculoDatabase> findByPlaca(String placa);

    @EntityGraph(attributePaths = {"modelo", "modelo.marca"})
    List<VeiculoDatabase> findByClienteIdOrderById(Long clienteId);

    @EntityGraph(attributePaths = {"modelo", "modelo.marca"})
    Page<VeiculoDatabase> findAllBy(Pageable pageable);

    boolean existsByClienteId(Long clienteId);
}
