package com.grupo52.os.gateway.impl;

import com.grupo52.os.domain.Marca;
import com.grupo52.os.domain.Modelo;
import com.grupo52.os.gateway.MarcaGateway;
import com.grupo52.os.gateway.database.model.MarcaDatabase;
import com.grupo52.os.gateway.database.repository.MarcaRepository;
import com.grupo52.os.gateway.database.repository.ModeloRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class MarcaGatewayImpl implements MarcaGateway {

    private static final Sort POR_NOME = Sort.by("nome");

    private final MarcaRepository repository;
    private final ModeloRepository modeloRepository;

    @Override
    public List<Marca> listarMarcas() {
        return repository.findAll(POR_NOME).stream().map(MarcaDatabase::toDomain).toList();
    }

    @Override
    public boolean existeMarca(Long marcaId) {
        return repository.existsById(marcaId);
    }

    // a resposta só usa id e nome, sem carregar a marca de novo
    @Override
    public List<Modelo> listarModelos(Long marcaId) {
        return modeloRepository.findByMarcaId(marcaId, POR_NOME).stream()
                .map(m -> new Modelo(m.getId(), m.getNome(), null))
                .toList();
    }
}
