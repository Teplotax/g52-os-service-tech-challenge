package com.grupo52.os.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Constraint(validatedBy = DocumentoPorTipoValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface DocumentoPorTipo {
    String message() default "documento: documento inválido para o tipo informado";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
