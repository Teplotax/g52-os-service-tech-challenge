package com.grupo52.os.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("app.saga")
public record SagaProperties(Duration prazoAprovacao, Duration prazoAquisicao, Duration prazoPagamento,
                             Duration prazoNovaCobranca, Duration prazoCompensacao) {
}
