package com.grupo52.os.domain;

import com.grupo52.os.domain.enums.TipoEventoSaga;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SagaEvento {
    private Long id;
    private TipoEventoSaga tipo;
    private String mensagem;
    private UUID messageId;
    private String payload;
    private LocalDateTime ocorridoEm;
}
