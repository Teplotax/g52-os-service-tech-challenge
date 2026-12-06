package com.grupo52.os.handler;

import com.grupo52.os.exception.GatewayException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void falhaDeGatewayViraBadGateway() {
        var r = handler.gateway(new GatewayException("sqs fora", new RuntimeException()));
        assertThat(r.getStatusCode().value()).isEqualTo(502);
        assertThat(r.getBody().message()).isEqualTo("sqs fora");
    }

    @Test
    void erroInesperadoViraInterno() {
        var r = handler.inesperado(new IllegalStateException("x"));
        assertThat(r.getStatusCode().value()).isEqualTo(500);
    }

    @Test
    void restricao() {
        @SuppressWarnings("unchecked")
        ConstraintViolation<Object> v = mock(ConstraintViolation.class);
        when(v.getMessage()).thenReturn("inválido");
        var r = handler.restricao(new ConstraintViolationException(Set.of(v)));
        assertThat(r.getBody().messages()).containsExactly("inválido");
    }

    @Test
    void parametroInvalido() {
        HandlerMethodValidationException e = mock(HandlerMethodValidationException.class);
        doReturn(List.of(new DefaultMessageSourceResolvable(null, null, "documento ruim"))).when(e).getAllErrors();
        assertThat(handler.parametroInvalido(e).getBody().messages()).containsExactly("documento ruim");
    }

    @Test
    void tipoSemClasseConhecida() {
        var e = new MethodArgumentTypeMismatchException("x", null, "id", null, null);
        assertThat(handler.tipoInvalido(e).getBody().message()).contains("desconhecido");
    }
}
