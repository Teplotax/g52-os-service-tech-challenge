package com.grupo52.os.gateway.database.repository;

import com.grupo52.os.gateway.database.model.MarcaDatabase;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MarcaRepository extends JpaRepository<MarcaDatabase, Long> {
}
