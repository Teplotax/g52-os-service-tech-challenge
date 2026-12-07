package com.grupo52.os.gateway.database.repository;

import com.grupo52.os.gateway.database.model.OrdemDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface OrdemRepository extends JpaRepository<OrdemDatabase, Long>, JpaSpecificationExecutor<OrdemDatabase> {

    @EntityGraph(attributePaths = {"cliente", "veiculo", "veiculo.modelo", "veiculo.modelo.marca"})
    Optional<OrdemDatabase> findWithRelacoesById(Long id);

    @Override
    @EntityGraph(attributePaths = {"cliente", "veiculo", "veiculo.modelo", "veiculo.modelo.marca"})
    Page<OrdemDatabase> findAll(Specification<OrdemDatabase> spec, Pageable pageable);

    boolean existsByClienteId(Long clienteId);

    boolean existsByVeiculoId(Long veiculoId);
}
