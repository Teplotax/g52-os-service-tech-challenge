package com.grupo52.os.config;

import com.grupo52.os.messaging.FilasProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

import java.time.Clock;

@Configuration
@EnableScheduling
@EnableConfigurationProperties({FilasProperties.class, SagaProperties.class})
public class AppConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    // credenciais pela cadeia padrão: no cluster vem do irsa (web identity)
    @Bean(destroyMethod = "close")
    @ConditionalOnExpression("${app.outbox.publicar:false} or ${app.filas.consumir:false}")
    public SqsClient sqsClient(@Value("${app.aws.region}") String region) {
        return SqsClient.builder().region(Region.of(region)).build();
    }
}
