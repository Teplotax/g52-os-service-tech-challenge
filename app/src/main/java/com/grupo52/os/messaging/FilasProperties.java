package com.grupo52.os.messaging;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.filas")
public record FilasProperties(String entrada, String auth, String billing, String execution) {

    public String nome(String destino) {
        return switch (destino) {
            case "auth" -> auth;
            case "billing" -> billing;
            case "execution" -> execution;
            default -> null;
        };
    }
}
