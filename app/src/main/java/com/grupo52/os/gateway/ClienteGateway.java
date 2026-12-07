package com.grupo52.os.gateway;

import com.grupo52.os.domain.Cliente;
import com.grupo52.os.exception.GatewayException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface ClienteGateway {
    Cliente salvar(Cliente cliente) throws GatewayException;
    Optional<Cliente> buscar(Long id);
    Optional<Cliente> buscarPorDocumento(String documento);
    Page<Cliente> listar(Pageable pageable);
    void remover(Long id) throws GatewayException;
}
