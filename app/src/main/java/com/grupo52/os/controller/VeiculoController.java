package com.grupo52.os.controller;

import com.grupo52.os.domain.Veiculo;
import com.grupo52.os.dto.request.CreateVeiculoRequest;
import com.grupo52.os.dto.request.UpdateVeiculoRequest;
import com.grupo52.os.dto.response.PagedResponse;
import com.grupo52.os.dto.response.VeiculoResponse;
import com.grupo52.os.exception.GatewayException;
import com.grupo52.os.usecase.VeiculoUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/veiculos")
@RequiredArgsConstructor
public class VeiculoController {

    private final VeiculoUseCase useCase;

    @PostMapping
    public ResponseEntity<VeiculoResponse> criar(@Valid @RequestBody CreateVeiculoRequest request) throws GatewayException {
        Veiculo veiculo = useCase.criar(request.toDomain());
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(veiculo.getId()).toUri();
        return ResponseEntity.created(location).body(VeiculoResponse.fromDomain(veiculo));
    }

    @GetMapping
    public PagedResponse<VeiculoResponse> listar(@PageableDefault(sort = "id") Pageable pageable) {
        return PagedResponse.of(useCase.listar(pageable), VeiculoResponse::fromDomain);
    }

    @GetMapping("/{veiculoId}")
    public VeiculoResponse buscar(@PathVariable Long veiculoId) throws GatewayException {
        return VeiculoResponse.fromDomain(useCase.buscar(veiculoId));
    }

    @GetMapping("/placa/{placa}")
    public VeiculoResponse buscarPorPlaca(@PathVariable String placa) throws GatewayException {
        return VeiculoResponse.fromDomain(useCase.buscarPorPlaca(placa));
    }

    @PutMapping("/{veiculoId}")
    public VeiculoResponse atualizar(@PathVariable Long veiculoId, @Valid @RequestBody UpdateVeiculoRequest request)
            throws GatewayException {
        return VeiculoResponse.fromDomain(useCase.atualizar(request.toDomain(veiculoId)));
    }

    @DeleteMapping("/{veiculoId}")
    public ResponseEntity<Void> remover(@PathVariable Long veiculoId) throws GatewayException {
        useCase.remover(veiculoId);
        return ResponseEntity.noContent().build();
    }
}
