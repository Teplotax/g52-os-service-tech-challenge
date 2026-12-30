package com.grupo52.os.gateway;

import com.grupo52.os.domain.Saga;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SagaGateway {
    Saga salvar(Saga saga);
    Optional<Saga> buscarPorOs(Long osId);
    List<Saga> vencidas(LocalDateTime agora, int lote);
}
