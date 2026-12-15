package com.grupo52.os.dto.comando;

import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.Map;

// comandos pequenos da saga (docs/arquitetura/mensagens.md)
public final class Comandos {

    public static final String RESERVAR_ITENS = "ReservarItens";
    public static final String CRIAR_COBRANCA = "CriarCobranca";
    public static final String LIBERAR_PARA_EXECUCAO = "LiberarParaExecucao";
    public static final String EMITIR_NOTA_FISCAL = "EmitirNotaFiscal";

    public static final Map<String, Object> VAZIO = Map.of();

    private Comandos() {}

    public record ReservarItens(JsonNode servicos) {}

    public record CriarCobranca(BigDecimal valor, JsonNode servicos) {}
}
