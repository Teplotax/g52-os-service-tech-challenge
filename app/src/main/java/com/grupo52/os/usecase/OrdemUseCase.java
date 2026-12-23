package com.grupo52.os.usecase;

import com.grupo52.os.config.ClienteAutenticado;
import com.grupo52.os.domain.Cliente;
import com.grupo52.os.domain.FiltroOrdem;
import com.grupo52.os.domain.Ordem;
import com.grupo52.os.domain.Veiculo;
import com.grupo52.os.domain.enums.Status;
import com.grupo52.os.exception.GatewayException;
import com.grupo52.os.exception.NotFoundGatewayException;
import com.grupo52.os.exception.ValidationException;
import com.grupo52.os.gateway.ClienteGateway;
import com.grupo52.os.gateway.OrdemGateway;
import com.grupo52.os.gateway.VeiculoGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// abertura, consulta, cancelamento e entrega; o resto do fluxo vem pela saga
@Service
@RequiredArgsConstructor
public class OrdemUseCase {

    private static final String NAO_ENCONTRADA = "Ordem de serviço não encontrada";

    private final OrdemGateway ordemGateway;
    private final VeiculoGateway veiculoGateway;
    private final ClienteGateway clienteGateway;
    private final SagaUseCase sagaUseCase;

    @Transactional(rollbackFor = Exception.class)
    public Ordem criar(String placa, String sintomas, String tagChave) throws GatewayException {
        Veiculo veiculo = veiculoGateway.buscarPorPlaca(placa)
                .orElseThrow(() -> new NotFoundGatewayException("Veículo não encontrado"));
        Cliente cliente = clienteGateway.buscar(veiculo.getClienteId())
                .orElseThrow(() -> new NotFoundGatewayException("Cliente não encontrado"));
        Ordem os = ordemGateway.salvar(Ordem.nova(cliente, veiculo, sintomas, tagChave));
        sagaUseCase.iniciar(os);
        return os;
    }

    public Ordem buscar(Long id) throws NotFoundGatewayException {
        Ordem os = ordemGateway.buscar(id).orElseThrow(() -> new NotFoundGatewayException(NAO_ENCONTRADA));
        ClienteAutenticado.verificar(os.getCliente().getDocumento(), NAO_ENCONTRADA);
        return os;
    }

    // cliente só lista as próprias OS, o filtro de documento que vier é ignorado
    public Page<Ordem> listar(FiltroOrdem filtro, Pageable pageable) {
        FiltroOrdem efetivo = ClienteAutenticado.cpf().map(filtro::comDocumento).orElse(filtro);
        return ordemGateway.listar(efetivo, pageable);
    }

    @Transactional(rollbackFor = Exception.class)
    public Ordem cancelar(Long id) throws GatewayException, ValidationException {
        Ordem os = buscar(id);
        // com saga, a OS só fica CANCELADA depois que as compensações forem confirmadas
        if (sagaUseCase.cancelar(os)) return os;
        os.alterarStatus(Status.CANCELADA);
        return ordemGateway.salvar(os);
    }

    @Transactional(rollbackFor = Exception.class)
    public Ordem entregar(Long id) throws GatewayException, ValidationException {
        Ordem os = buscar(id);
        os.entregar();
        Ordem salva = ordemGateway.salvar(os);
        if (salva.getStatus() == Status.ENTREGUE) sagaUseCase.emitirNotaFiscal(salva);
        return salva;
    }
}
