package com.grupo52.os.gateway;

import com.grupo52.os.domain.Veiculo;
import com.grupo52.os.exception.GatewayException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface VeiculoGateway {
    Veiculo salvar(Veiculo veiculo) throws GatewayException;
    Optional<Veiculo> buscar(Long id);
    Optional<Veiculo> buscarPorPlaca(String placa);
    Page<Veiculo> listar(Pageable pageable);
    List<Veiculo> listarPorCliente(Long clienteId);
    void remover(Long id) throws GatewayException;
}
