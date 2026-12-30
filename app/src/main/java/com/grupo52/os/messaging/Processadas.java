package com.grupo52.os.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDateTime;

// jdbc puro não usa o default_schema do jpa, por isso o os. no nome
// deduplicação do consumo: o insert vai na transação do efeito, então uma repetida desfaz tudo
@Component
@RequiredArgsConstructor
public class Processadas {

    private final JdbcTemplate jdbc;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(Resposta r) {
        try {
            jdbc.update("insert into os.mensagem_processada (message_id, tipo, processada_em) values (?, ?, ?)",
                    r.messageId(), r.type(), Timestamp.valueOf(LocalDateTime.now(clock)));
        } catch (DuplicateKeyException e) {
            throw new MensagemDuplicada(r.messageId());
        }
    }

    public int apagarAntesDe(LocalDateTime limite) {
        return jdbc.update("delete from os.mensagem_processada where processada_em < ?", Timestamp.valueOf(limite));
    }
}
