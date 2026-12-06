package com.grupo52.os.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PlacaValidator implements ConstraintValidator<Placa, String> {

    // antiga (ABC1234) ou mercosul (ABC1D23)
    private static final String PLACA = "^[A-Z]{3}[0-9][A-Z0-9][0-9]{2}$";

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || value.toUpperCase().matches(PLACA);
    }
}
