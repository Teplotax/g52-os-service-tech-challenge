-- deduplicação do consumo da fila de respostas; o insert vai na transação do efeito
CREATE TABLE mensagem_processada (
    message_id VARCHAR(100) PRIMARY KEY,
    tipo VARCHAR(100) NOT NULL,
    processada_em TIMESTAMP NOT NULL
);
CREATE INDEX idx_mensagem_processada_em ON mensagem_processada (processada_em);
