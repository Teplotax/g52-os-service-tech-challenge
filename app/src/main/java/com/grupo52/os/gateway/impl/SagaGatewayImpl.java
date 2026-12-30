package com.grupo52.os.gateway.impl;

import com.grupo52.os.domain.Saga;
import com.grupo52.os.domain.enums.EstadoSaga;
import com.grupo52.os.gateway.SagaGateway;
import com.grupo52.os.gateway.database.model.SagaDatabase;
import com.grupo52.os.gateway.database.repository.SagaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class SagaGatewayImpl implements SagaGateway {

    private final SagaRepository repository;

    // versão do domínio diferente da do banco: outra réplica mudou a saga no meio do caminho
    @Override
    @Transactional
    public Saga salvar(Saga saga) {
        SagaDatabase entity = repository.findById(saga.getId()).orElse(null);
        if (entity == null) {
            entity = SagaDatabase.fromDomain(saga);
        } else {
            if (!Objects.equals(entity.getVersao(), saga.getVersao())) {
                throw new ObjectOptimisticLockingFailureException(SagaDatabase.class, saga.getId());
            }
            entity.atualizar(saga);
        }
        return repository.saveAndFlush(entity).toDomain();
    }

    // o lock só vale dentro da transação de quem chama
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public List<Saga> vencidas(LocalDateTime agora, int lote) {
        return repository.vencidas(List.of(EstadoSaga.EM_ANDAMENTO, EstadoSaga.COMPENSANDO), agora, Limit.of(lote))
                .stream().map(SagaDatabase::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Saga> buscarPorOs(Long osId) {
        return repository.findByOsId(osId).map(SagaDatabase::toDomain);
    }
}
