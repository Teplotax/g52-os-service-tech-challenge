package com.grupo52.os.controller;

import com.grupo52.os.dto.response.MarcaResponse;
import com.grupo52.os.dto.response.ModeloResponse;
import com.grupo52.os.exception.GatewayException;
import com.grupo52.os.usecase.MarcaUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/marcas")
@RequiredArgsConstructor
public class MarcaController {

    private final MarcaUseCase useCase;

    @GetMapping
    public List<MarcaResponse> listar() {
        return useCase.listarMarcas().stream().map(MarcaResponse::fromDomain).toList();
    }

    @GetMapping("/{marcaId}/modelos")
    public List<ModeloResponse> modelos(@PathVariable Long marcaId) throws GatewayException {
        return useCase.listarModelos(marcaId).stream().map(ModeloResponse::fromDomain).toList();
    }
}
