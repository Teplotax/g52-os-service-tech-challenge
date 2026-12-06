package com.grupo52.os.gateway;

import com.grupo52.os.domain.FiltroOrdem;
import com.grupo52.os.domain.Ordem;
import com.grupo52.os.exception.GatewayException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface OrdemGateway {
    Ordem salvar(Ordem ordem) throws GatewayException;
    Optional<Ordem> buscar(Long id);
    Page<Ordem> listar(FiltroOrdem filtro, Pageable pageable);
    boolean existePorCliente(Long clienteId);
    boolean existePorVeiculo(Long veiculoId);
}
