package com.grupo52.os.controller;

import com.grupo52.os.domain.Cliente;
import com.grupo52.os.dto.request.CreateClienteRequest;
import com.grupo52.os.dto.request.UpdateClienteRequest;
import com.grupo52.os.dto.response.ClienteResponse;
import com.grupo52.os.dto.response.PagedResponse;
import com.grupo52.os.dto.response.VeiculoResponse;
import com.grupo52.os.exception.GatewayException;
import com.grupo52.os.usecase.ClienteUseCase;
import com.grupo52.os.validation.Documento;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping("/clientes")
@RequiredArgsConstructor
public class ClienteController {

    private final ClienteUseCase useCase;

    @PostMapping
    public ResponseEntity<ClienteResponse> criar(@Valid @RequestBody CreateClienteRequest request) throws GatewayException {
        Cliente cliente = useCase.criar(request.toDomain());
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(cliente.getId()).toUri();
        return ResponseEntity.created(location).body(ClienteResponse.fromDomain(cliente));
    }

    @GetMapping
    public PagedResponse<ClienteResponse> listar(@PageableDefault(sort = "id") Pageable pageable) {
        return PagedResponse.of(useCase.listar(pageable), ClienteResponse::fromDomain);
    }

    @GetMapping("/{clienteId}")
    public ClienteResponse buscar(@PathVariable Long clienteId) throws GatewayException {
        return ClienteResponse.fromDomain(useCase.buscar(clienteId));
    }

    @GetMapping("/{clienteId}/veiculos")
    public List<VeiculoResponse> veiculos(@PathVariable Long clienteId) throws GatewayException {
        return useCase.veiculos(clienteId).stream().map(VeiculoResponse::fromDomain).toList();
    }

    @GetMapping("/documento/{documento}")
    public ClienteResponse buscarPorDocumento(@PathVariable @Documento String documento) throws GatewayException {
        return ClienteResponse.fromDomain(useCase.buscarPorDocumento(documento));
    }

    @GetMapping("/documento/{documento}/veiculos")
    public List<VeiculoResponse> veiculosPorDocumento(@PathVariable @Documento String documento) throws GatewayException {
        return useCase.veiculosPorDocumento(documento).stream().map(VeiculoResponse::fromDomain).toList();
    }

    @PutMapping("/{clienteId}")
    public ClienteResponse atualizar(@PathVariable Long clienteId, @Valid @RequestBody UpdateClienteRequest request)
            throws GatewayException {
        return ClienteResponse.fromDomain(useCase.atualizar(request.toDomain(clienteId)));
    }

    @DeleteMapping("/{clienteId}")
    public ResponseEntity<Void> remover(@PathVariable Long clienteId) throws GatewayException {
        useCase.remover(clienteId);
        return ResponseEntity.noContent().build();
    }
}
