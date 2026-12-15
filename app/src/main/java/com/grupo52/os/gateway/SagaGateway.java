package com.grupo52.os.gateway;

import com.grupo52.os.domain.Saga;

import java.util.Optional;

public interface SagaGateway {
    Saga salvar(Saga saga);
    Optional<Saga> buscarPorOs(Long osId);
}
