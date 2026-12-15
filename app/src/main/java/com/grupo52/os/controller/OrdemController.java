package com.grupo52.os.controller;

import com.grupo52.os.domain.FiltroOrdem;
import com.grupo52.os.domain.Ordem;
import com.grupo52.os.domain.enums.Complexidade;
import com.grupo52.os.domain.enums.Status;
import com.grupo52.os.dto.request.CreateOrdemRequest;
import com.grupo52.os.dto.response.OrdemResponse;
import com.grupo52.os.dto.response.PagedResponse;
import com.grupo52.os.dto.response.SagaResponse;
import com.grupo52.os.exception.GatewayException;
import com.grupo52.os.exception.ValidationException;
import com.grupo52.os.usecase.OrdemUseCase;
import com.grupo52.os.usecase.SagaUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDate;

@RestController
@RequestMapping("/ordensDeServico")
@RequiredArgsConstructor
public class OrdemController {

    private final OrdemUseCase useCase;
    private final SagaUseCase sagaUseCase;

    @PostMapping
    public ResponseEntity<OrdemResponse> criar(@Valid @RequestBody CreateOrdemRequest request) throws GatewayException {
        Ordem os = useCase.criar(request.placa(), request.sintomas(), request.tagChave());
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(os.getId()).toUri();
        return ResponseEntity.created(location).body(OrdemResponse.detalhe(os));
    }

    @GetMapping
    public PagedResponse<OrdemResponse> listar(
            @RequestParam(required = false) String placa,
            @RequestParam(required = false) String documentoCliente,
            @RequestParam(required = false) Status status,
            @RequestParam(required = false) Complexidade complexidade,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @PageableDefault(sort = "criadaEm", direction = Sort.Direction.DESC) Pageable pageable) {
        FiltroOrdem filtro = new FiltroOrdem(placa, documentoCliente, status, complexidade, dataInicio, dataFim);
        return PagedResponse.of(useCase.listar(filtro, pageable), OrdemResponse::resumo);
    }

    @GetMapping("/{osId}")
    public OrdemResponse buscar(@PathVariable Long osId) throws GatewayException {
        return OrdemResponse.detalhe(useCase.buscar(osId));
    }

    // só a equipe: passos, comandos e respostas da saga, para acompanhar e demonstrar
    @GetMapping("/{osId}/saga")
    public SagaResponse saga(@PathVariable Long osId) throws GatewayException {
        return SagaResponse.of(sagaUseCase.buscar(osId));
    }

    // 202 enquanto a saga desfaz os passos; a OS fica CANCELADA no fim
    @PostMapping("/{osId}/cancelar")
    public ResponseEntity<OrdemResponse> cancelar(@PathVariable Long osId) throws GatewayException, ValidationException {
        Ordem os = useCase.cancelar(osId);
        return ResponseEntity.status(os.getStatus() == Status.CANCELADA ? HttpStatus.OK : HttpStatus.ACCEPTED)
                .body(OrdemResponse.detalhe(os));
    }

    @PostMapping("/{osId}/entregar")
    public OrdemResponse entregar(@PathVariable Long osId) throws GatewayException, ValidationException {
        return OrdemResponse.detalhe(useCase.entregar(osId));
    }
}
