package com.grupo52.os.domain;

import com.grupo52.os.domain.enums.Complexidade;
import com.grupo52.os.domain.enums.Status;

import java.time.LocalDate;

public record FiltroOrdem(String placa, String documentoCliente, Status status, Complexidade complexidade,
                          LocalDate dataInicio, LocalDate dataFim) {

    public FiltroOrdem comDocumento(String documento) {
        return new FiltroOrdem(placa, documento, status, complexidade, dataInicio, dataFim);
    }
}
