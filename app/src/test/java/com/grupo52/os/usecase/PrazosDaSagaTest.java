package com.grupo52.os.usecase;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class PrazosDaSagaTest {

    @Test
    void verificaComOHorarioDoRelogio() {
        SagaUseCase saga = mock(SagaUseCase.class);
        Clock clock = Clock.fixed(Instant.parse("2026-12-14T10:00:00Z"), ZoneOffset.UTC);
        new PrazosDaSaga(saga, clock).verificar();
        verify(saga).vencerPrazos(LocalDateTime.of(2026, 12, 14, 10, 0), PrazosDaSaga.LOTE);
    }
}
