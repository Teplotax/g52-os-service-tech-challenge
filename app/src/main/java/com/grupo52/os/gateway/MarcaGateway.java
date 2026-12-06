package com.grupo52.os.gateway;

import com.grupo52.os.domain.Marca;
import com.grupo52.os.domain.Modelo;

import java.util.List;

public interface MarcaGateway {
    List<Marca> listarMarcas();
    boolean existeMarca(Long marcaId);
    List<Modelo> listarModelos(Long marcaId);
}
