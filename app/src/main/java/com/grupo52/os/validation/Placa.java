package com.grupo52.os.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Constraint(validatedBy = PlacaValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface Placa {
    String message() default "Placa inválida, deve estar no formato ABC1234 ou ABC1D23";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
