package com.grupo52.os.integracao;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Limit;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxIntegracaoTest extends IntegracaoBase {

    @Test
    void pendentesDoSeedSaemEmOrdemERespeitamOLimite() {
        var lote = outboxRepository.pendentes(LocalDateTime.now().plusMinutes(1), Limit.of(3));
        assertThat(lote).hasSize(3).allSatisfy(o -> assertThat(o.getEnviadoEm()).isNull());

        lote.forEach(o -> o.enviada(LocalDateTime.now()));
        outboxRepository.flush();
        assertThat(outboxRepository.pendentes(LocalDateTime.now().plusMinutes(1), Limit.of(10))).hasSize(1);
        assertThat(outboxRepository.pendentes(LocalDateTime.now().minusDays(1), Limit.of(10))).isEmpty();
    }
}
