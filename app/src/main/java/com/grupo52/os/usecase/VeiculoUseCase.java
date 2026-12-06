package com.grupo52.os.usecase;

import com.grupo52.os.domain.Veiculo;
import com.grupo52.os.exception.ConflictGatewayException;
import com.grupo52.os.exception.GatewayException;
import com.grupo52.os.exception.NotFoundGatewayException;
import com.grupo52.os.gateway.ClienteGateway;
import com.grupo52.os.gateway.OrdemGateway;
import com.grupo52.os.gateway.VeiculoGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VeiculoUseCase {

    private final VeiculoGateway veiculoGateway;
    private final ClienteGateway clienteGateway;
    private final OrdemGateway ordemGateway;

    @Transactional(rollbackFor = Exception.class)
    public Veiculo criar(Veiculo veiculo) throws GatewayException {
        exigirCliente(veiculo.getClienteId());
        exigirPlacaLivre(veiculo.getPlaca());
        return veiculoGateway.salvar(veiculo);
    }

    @Transactional(rollbackFor = Exception.class)
    public Veiculo atualizar(Veiculo parcial) throws GatewayException {
        Veiculo atual = buscar(parcial.getId());
        Veiculo novo = atual.mesclar(parcial);
        if (!novo.getClienteId().equals(atual.getClienteId())) exigirCliente(novo.getClienteId());
        if (!novo.getPlaca().equals(atual.getPlaca())) exigirPlacaLivre(novo.getPlaca());
        return veiculoGateway.salvar(novo);
    }

    @Transactional(rollbackFor = Exception.class)
    public void remover(Long id) throws GatewayException {
        buscar(id);
        if (ordemGateway.existePorVeiculo(id)) {
            throw new ConflictGatewayException("Veículo possui ordens de serviço e não pode ser removido");
        }
        veiculoGateway.remover(id);
    }

    public Veiculo buscar(Long id) throws NotFoundGatewayException {
        return veiculoGateway.buscar(id).orElseThrow(() -> new NotFoundGatewayException("Veículo não encontrado"));
    }

    public Veiculo buscarPorPlaca(String placa) throws NotFoundGatewayException {
        return veiculoGateway.buscarPorPlaca(placa).orElseThrow(() -> new NotFoundGatewayException("Veículo não encontrado"));
    }

    public Page<Veiculo> listar(Pageable pageable) {
        return veiculoGateway.listar(pageable);
    }

    private void exigirCliente(Long clienteId) throws NotFoundGatewayException {
        if (clienteGateway.buscar(clienteId).isEmpty()) {
            throw new NotFoundGatewayException("Cliente não encontrado");
        }
    }

    private void exigirPlacaLivre(String placa) throws ConflictGatewayException {
        if (veiculoGateway.buscarPorPlaca(placa).isPresent()) {
            throw new ConflictGatewayException("Placa já cadastrada");
        }
    }
}
