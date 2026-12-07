package com.grupo52.os.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

// no update os dois podem vir vazios; se vier um, o outro tem que bater
public class DocumentoPorTipoValidator implements ConstraintValidator<DocumentoPorTipo, DocumentoTipado> {

    @Override
    public boolean isValid(DocumentoTipado value, ConstraintValidatorContext context) {
        if (value.tipoDocumento() == null && value.documento() == null) return true;
        if (value.documento() == null) return false;
        return switch (String.valueOf(value.tipoDocumento())) {
            case "CPF" -> Documentos.cpfValido(value.documento());
            case "CNPJ" -> Documentos.cnpjValido(value.documento());
            default -> false;
        };
    }
}
