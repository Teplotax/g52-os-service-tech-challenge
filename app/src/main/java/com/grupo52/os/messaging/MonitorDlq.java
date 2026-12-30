package com.grupo52.os.messaging;

import com.grupo52.os.observability.EventosNegocio;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.QueueAttributeName;

import java.util.stream.Stream;

// quantas mensagens tem em cada dlq da saga e da projeção de clientes, para o dashboard e o alerta
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.filas.consumir", havingValue = "true")
public class MonitorDlq {

    private static final QueueAttributeName MENSAGENS = QueueAttributeName.APPROXIMATE_NUMBER_OF_MESSAGES;

    private final SqsClient sqs;
    private final FilasProperties filas;

    @Scheduled(fixedDelayString = "${app.filas.intervalo-dlq-ms:60000}")
    public void verificar() {
        Stream.of(filas.entrada(), filas.billing(), filas.execution(), filas.auth())
                .filter(f -> f != null && !f.isBlank())
                .forEach(f -> medir(f + "-dlq"));
    }

    private void medir(String dlq) {
        try {
            String url = sqs.getQueueUrl(r -> r.queueName(dlq)).queueUrl();
            String total = sqs.getQueueAttributes(r -> r.queueUrl(url).attributeNames(MENSAGENS)).attributes().get(MENSAGENS);
            EventosNegocio.dlq(dlq, Integer.parseInt(total));
        } catch (Exception e) {
            log.warn("não deu para ler a {}: {}", dlq, e.getMessage());
        }
    }
}
