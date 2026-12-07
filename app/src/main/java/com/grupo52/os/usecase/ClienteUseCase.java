package com.grupo52.os.usecase;

import com.grupo52.os.config.ClienteAutenticado;
import com.grupo52.os.domain.Cliente;
import com.grupo52.os.domain.Veiculo;
import com.grupo52.os.dto.evento.ClienteAtualizado;
import com.grupo52.os.dto.evento.ClienteRemovido;
import com.grupo52.os.exception.ConflictGatewayException;
import com.grupo52.os.exception.GatewayException;
import com.grupo52.os.exception.NotFoundGatewayException;
import com.grupo52.os.gateway.ClienteGateway;
import com.grupo52.os.gateway.OrdemGateway;
import com.grupo52.os.gateway.VeiculoGateway;
import com.grupo52.os.messaging.Destino;
import com.grupo52.os.messaging.Outbox;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// toda mudança de cadastro vai para a projeção da lambda pela outbox, na mesma transação
@Service
@RequiredArgsConstructor
public class ClienteUseCase {

    private static final String NAO_ENCONTRADO = "Cliente não encontrado";

    private final ClienteGateway clienteGateway;
    private final VeiculoGateway veiculoGateway;
    private final OrdemGateway ordemGateway;
    private final Outbox outbox;

    @Transactional(rollbackFor = Exception.class)
    public Cliente criar(Cliente cliente) throws GatewayException {
        if (clienteGateway.buscarPorDocumento(cliente.getDocumento()).isPresent()) {
            throw new ConflictGatewayException("Documento já cadastrado");
        }
        Cliente salvo = clienteGateway.salvar(cliente);
        outbox.registrar(Destino.AUTH, ClienteAtualizado.TIPO, null, ClienteAtualizado.of(salvo));
        return salvo;
    }

    @Transactional(rollbackFor = Exception.class)
    public Cliente atualizar(Cliente parcial) throws GatewayException {
        Cliente atual = buscar(parcial.getId());
        Cliente novo = atual.mesclar(parcial);
        boolean trocouDocumento = !novo.getDocumento().equals(atual.getDocumento());
        if (trocouDocumento && clienteGateway.buscarPorDocumento(novo.getDocumento()).isPresent()) {
            throw new ConflictGatewayException("Documento já cadastrado");
        }
        Cliente salvo = clienteGateway.salvar(novo);
        // a projeção é por documento, então o antigo sai antes
        if (trocouDocumento) {
            outbox.registrar(Destino.AUTH, ClienteRemovido.TIPO, null, new ClienteRemovido(atual.getId(), atual.getDocumento()));
        }
        outbox.registrar(Destino.AUTH, ClienteAtualizado.TIPO, null, ClienteAtualizado.of(salvo));
        return salvo;
    }

    @Transactional(rollbackFor = Exception.class)
    public void remover(Long id) throws GatewayException {
        Cliente cliente = buscar(id);
        if (ordemGateway.existePorCliente(id)) {
            throw new ConflictGatewayException("Cliente possui ordens de serviço e não pode ser removido");
        }
        for (Veiculo v : veiculoGateway.listarPorCliente(id)) {
            veiculoGateway.remover(v.getId());
        }
        clienteGateway.remover(id);
        outbox.registrar(Destino.AUTH, ClienteRemovido.TIPO, null, new ClienteRemovido(id, cliente.getDocumento()));
    }

    public Cliente buscar(Long id) throws NotFoundGatewayException {
        return clienteGateway.buscar(id).orElseThrow(() -> new NotFoundGatewayException(NAO_ENCONTRADO));
    }

    public Cliente buscarPorDocumento(String documento) throws NotFoundGatewayException {
        ClienteAutenticado.verificar(documento, NAO_ENCONTRADO);
        return clienteGateway.buscarPorDocumento(documento).orElseThrow(() -> new NotFoundGatewayException(NAO_ENCONTRADO));
    }

    public Page<Cliente> listar(Pageable pageable) {
        return clienteGateway.listar(pageable);
    }

    public List<Veiculo> veiculos(Long clienteId) throws NotFoundGatewayException {
        return veiculoGateway.listarPorCliente(buscar(clienteId).getId());
    }

    public List<Veiculo> veiculosPorDocumento(String documento) throws NotFoundGatewayException {
        return veiculoGateway.listarPorCliente(buscarPorDocumento(documento).getId());
    }
}
