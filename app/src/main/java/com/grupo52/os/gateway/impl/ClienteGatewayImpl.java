package com.grupo52.os.gateway.impl;

import com.grupo52.os.domain.Cliente;
import com.grupo52.os.exception.ConflictGatewayException;
import com.grupo52.os.exception.GatewayException;
import com.grupo52.os.gateway.ClienteGateway;
import com.grupo52.os.gateway.database.model.ClienteDatabase;
import com.grupo52.os.gateway.database.repository.ClienteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ClienteGatewayImpl implements ClienteGateway {

    private final ClienteRepository repository;

    @Override
    public Cliente salvar(Cliente cliente) throws GatewayException {
        try {
            return repository.saveAndFlush(ClienteDatabase.fromDomain(cliente)).toDomain();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictGatewayException("Documento já cadastrado");
        }
    }

    @Override
    public Optional<Cliente> buscar(Long id) {
        return repository.findById(id).map(ClienteDatabase::toDomain);
    }

    @Override
    public Optional<Cliente> buscarPorDocumento(String documento) {
        return repository.findByDocumento(documento).map(ClienteDatabase::toDomain);
    }

    @Override
    public Page<Cliente> listar(Pageable pageable) {
        return repository.findAll(pageable).map(ClienteDatabase::toDomain);
    }

    @Override
    public void remover(Long id) throws GatewayException {
        try {
            repository.deleteById(id);
            repository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictGatewayException("Cliente possui registros vinculados");
        }
    }
}
