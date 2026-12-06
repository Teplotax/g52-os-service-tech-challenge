package com.grupo52.os.handler;

import com.grupo52.os.exception.GatewayException;
import com.grupo52.os.exception.ValidationException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;
import java.util.stream.Stream;

import static org.springframework.http.HttpStatus.*;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> corpoInvalido(MethodArgumentNotValidException e) {
        List<String> erros = Stream.concat(
                e.getBindingResult().getFieldErrors().stream().map(f -> f.getField() + ": " + f.getDefaultMessage()),
                e.getBindingResult().getGlobalErrors().stream().map(g -> g.getDefaultMessage())).toList();
        return erro(BAD_REQUEST, new ErrorResponse(null, erros, "Invalid Request Body"));
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> parametroInvalido(HandlerMethodValidationException e) {
        List<String> erros = e.getAllErrors().stream().map(m -> m.getDefaultMessage()).toList();
        return erro(BAD_REQUEST, new ErrorResponse(null, erros, BAD_REQUEST.toString()));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> restricao(ConstraintViolationException e) {
        List<String> erros = e.getConstraintViolations().stream().map(ConstraintViolation::getMessage).toList();
        return erro(BAD_REQUEST, new ErrorResponse(null, erros, BAD_REQUEST.toString()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> tipoInvalido(MethodArgumentTypeMismatchException e) {
        String tipo = e.getRequiredType() == null ? "desconhecido" : e.getRequiredType().getSimpleName();
        return erro(BAD_REQUEST, new ErrorResponse(String.format("'%s': Tipo de dado inválido para '%s'. Tipo de dado esperado: %s",
                e.getName(), e.getValue(), tipo), BAD_REQUEST.toString()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> corpoIlegivel(HttpMessageNotReadableException e) {
        return erro(BAD_REQUEST, new ErrorResponse("Corpo da requisição inválido", BAD_REQUEST.toString()));
    }

    @ExceptionHandler(GatewayException.class)
    public ResponseEntity<ErrorResponse> gateway(GatewayException e) {
        if (e.getStatus() >= 500) log.error("falha no gateway", e);
        return erro(HttpStatus.valueOf(e.getStatus()), new ErrorResponse(e.getMessage(), HttpStatus.valueOf(e.getStatus()).toString()));
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorResponse> validacao(ValidationException e) {
        return erro(UNPROCESSABLE_CONTENT, new ErrorResponse(e.getMessage(), UNPROCESSABLE_CONTENT.toString()));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> naoEncontrado(NoResourceFoundException e) {
        return erro(NOT_FOUND, new ErrorResponse("Recurso não encontrado", NOT_FOUND.toString()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> inesperado(Exception e) {
        log.error("erro inesperado", e);
        return erro(INTERNAL_SERVER_ERROR, new ErrorResponse("Erro inesperado", INTERNAL_SERVER_ERROR.toString()));
    }

    private static ResponseEntity<ErrorResponse> erro(HttpStatus status, ErrorResponse body) {
        return ResponseEntity.status(status).body(body);
    }
}
