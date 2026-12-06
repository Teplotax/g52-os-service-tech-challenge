package com.grupo52.os.gateway.impl;

import com.grupo52.os.domain.FiltroOrdem;
import com.grupo52.os.domain.Ordem;
import com.grupo52.os.exception.ConflictGatewayException;
import com.grupo52.os.exception.GatewayException;
import com.grupo52.os.exception.NotFoundGatewayException;
import com.grupo52.os.gateway.OrdemGateway;
import com.grupo52.os.gateway.database.model.OrdemDatabase;
import com.grupo52.os.gateway.database.model.OrdemSpecification;
import com.grupo52.os.gateway.database.repository.ClienteRepository;
import com.grupo52.os.gateway.database.repository.OrdemRepository;
import com.grupo52.os.gateway.database.repository.VeiculoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class OrdemGatewayImpl implements OrdemGateway {

    private final OrdemRepository repository;
    private final ClienteRepository clienteRepository;
    private final VeiculoRepository veiculoRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Ordem salvar(Ordem ordem) throws GatewayException {
        OrdemDatabase entity;
        if (ordem.getId() == null) {
            entity = OrdemDatabase.fromDomain(ordem,
                    clienteRepository.getReferenceById(ordem.getCliente().getId()),
                    veiculoRepository.getReferenceById(ordem.getVeiculo().getId()));
        } else {
            entity = repository.findWithRelacoesById(ordem.getId())
                    .orElseThrow(() -> new NotFoundGatewayException("Ordem de serviço não encontrada"));
            entity.atualizar(ordem);
        }
        try {
            return repository.saveAndFlush(entity).toDomain(true);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictGatewayException("tagChave já está em uso em outra ordem de serviço");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Ordem> buscar(Long id) {
        return repository.findWithRelacoesById(id).map(os -> os.toDomain(true));
    }

    @Override
    public Page<Ordem> listar(FiltroOrdem filtro, Pageable pageable) {
        return repository.findAll(OrdemSpecification.filtros(filtro), pageable).map(os -> os.toDomain(false));
    }

    @Override
    public boolean existePorCliente(Long clienteId) {
        return repository.existsByClienteId(clienteId);
    }

    @Override
    public boolean existePorVeiculo(Long veiculoId) {
        return repository.existsByVeiculoId(veiculoId);
    }
}
