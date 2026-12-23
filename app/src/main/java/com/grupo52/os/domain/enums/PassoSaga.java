package com.grupo52.os.domain.enums;

// em que ponto a saga está esperando; a ordem segue a tabela de passos de docs/arquitetura/saga.md
public enum PassoSaga {
    INICIAR_DIAGNOSTICO,
    DIAGNOSTICO,
    GERAR_ORCAMENTO,
    APROVACAO,
    RESERVA,
    AQUISICAO,
    COBRANCA,
    PAGAMENTO,
    LIBERACAO,
    INICIO_EXECUCAO,
    EXECUCAO,
    FIM
}
