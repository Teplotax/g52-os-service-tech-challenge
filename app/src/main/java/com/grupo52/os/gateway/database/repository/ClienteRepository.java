package com.grupo52.os.gateway.database.repository;

import com.grupo52.os.gateway.database.model.ClienteDatabase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ClienteRepository extends JpaRepository<ClienteDatabase, Long> {

    Optional<ClienteDatabase> findByDocumento(String documento);
}
