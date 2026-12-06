package com.grupo52.os.usecase;

import com.grupo52.os.domain.Marca;
import com.grupo52.os.domain.Modelo;
import com.grupo52.os.exception.NotFoundGatewayException;
import com.grupo52.os.gateway.MarcaGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MarcaUseCase {

    private final MarcaGateway marcaGateway;

    public List<Marca> listarMarcas() {
        return marcaGateway.listarMarcas();
    }

    public List<Modelo> listarModelos(Long marcaId) throws NotFoundGatewayException {
        if (!marcaGateway.existeMarca(marcaId)) {
            throw new NotFoundGatewayException("Marca não encontrada");
        }
        return marcaGateway.listarModelos(marcaId);
    }
}
