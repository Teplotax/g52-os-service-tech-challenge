package com.grupo52.os.gateway.impl;

import com.grupo52.os.domain.Veiculo;
import com.grupo52.os.exception.ConflictGatewayException;
import com.grupo52.os.exception.GatewayException;
import com.grupo52.os.exception.NotFoundGatewayException;
import com.grupo52.os.gateway.VeiculoGateway;
import com.grupo52.os.gateway.database.model.ModeloDatabase;
import com.grupo52.os.gateway.database.model.VeiculoDatabase;
import com.grupo52.os.gateway.database.repository.ModeloRepository;
import com.grupo52.os.gateway.database.repository.VeiculoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class VeiculoGatewayImpl implements VeiculoGateway {

    private final VeiculoRepository repository;
    private final ModeloRepository modeloRepository;

    @Override
    public Veiculo salvar(Veiculo veiculo) throws GatewayException {
        ModeloDatabase modelo = modeloRepository.findWithMarcaById(veiculo.getModelo().getId())
                .orElseThrow(() -> new NotFoundGatewayException("Modelo não encontrado"));
        try {
            return repository.saveAndFlush(VeiculoDatabase.fromDomain(veiculo, modelo)).toDomain();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictGatewayException("Placa já cadastrada");
        }
    }

    @Override
    public Optional<Veiculo> buscar(Long id) {
        return repository.findWithModeloById(id).map(VeiculoDatabase::toDomain);
    }

    @Override
    public Optional<Veiculo> buscarPorPlaca(String placa) {
        return repository.findByPlaca(placa.toUpperCase()).map(VeiculoDatabase::toDomain);
    }

    @Override
    public Page<Veiculo> listar(Pageable pageable) {
        return repository.findAllBy(pageable).map(VeiculoDatabase::toDomain);
    }

    @Override
    public List<Veiculo> listarPorCliente(Long clienteId) {
        return repository.findByClienteIdOrderById(clienteId).stream().map(VeiculoDatabase::toDomain).toList();
    }

    @Override
    public void remover(Long id) throws GatewayException {
        try {
            repository.deleteById(id);
            repository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictGatewayException("Veículo possui ordens de serviço");
        }
    }
}
