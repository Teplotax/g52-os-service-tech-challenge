package com.grupo52.os.messaging;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.GetQueueAttributesResponse;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlRequest;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlResponse;
import software.amazon.awssdk.services.sqs.model.QueueAttributeName;
import software.amazon.awssdk.services.sqs.model.QueueDoesNotExistException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SuppressWarnings("unchecked")
class MonitorDlqTest {

    @Test
    void medeCadaDlqEUmaComErroNaoParaAsOutras() {
        SqsClient sqs = mock(SqsClient.class);
        List<String> nomes = new ArrayList<>();
        when(sqs.getQueueUrl(any(Consumer.class))).thenAnswer(inv -> {
            GetQueueUrlRequest.Builder req = GetQueueUrlRequest.builder();
            ((Consumer<GetQueueUrlRequest.Builder>) inv.getArgument(0)).accept(req);
            String nome = req.build().queueName();
            nomes.add(nome);
            if (nome.startsWith("billing")) throw QueueDoesNotExistException.builder().message("sem fila").build();
            return GetQueueUrlResponse.builder().queueUrl("https://sqs/" + nome).build();
        });
        when(sqs.getQueueAttributes(any(Consumer.class))).thenReturn(GetQueueAttributesResponse.builder()
                .attributes(Map.of(QueueAttributeName.APPROXIMATE_NUMBER_OF_MESSAGES, "2")).build());

        new MonitorDlq(sqs, new FilasProperties("respostas", "", "billing", "execution")).verificar();

        assertThat(nomes).containsExactly("respostas-dlq", "billing-dlq", "execution-dlq");
        verify(sqs, times(2)).getQueueAttributes(any(Consumer.class));
    }
}
