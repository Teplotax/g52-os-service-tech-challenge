package com.grupo52.os.messaging;

public enum Destino {
    AUTH, BILLING, EXECUTION;

    public String chave() {
        return name().toLowerCase();
    }
}
