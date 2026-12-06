package com.grupo52.os.validation;

import jakarta.validation.ConstraintValidatorContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ValidadoresTest {

    record Doc(String tipoDocumento, String documento) implements DocumentoTipado {}

    record Campos(String texto, Integer numero) {}

    @Test
    void cpfECnpj() {
        assertThat(Documentos.cpfValido("12345678909")).isTrue();
        assertThat(Documentos.cpfValido("98765432100")).isTrue();
        assertThat(Documentos.cpfValido("12345678900")).isFalse();
        assertThat(Documentos.cpfValido("12345678919")).isFalse();
        assertThat(Documentos.cpfValido("11111111111")).isFalse();
        assertThat(Documentos.cpfValido("123")).isFalse();
        assertThat(Documentos.cnpjValido("11222333000181")).isTrue();
        assertThat(Documentos.cnpjValido("72781890000127")).isTrue();
        assertThat(Documentos.cnpjValido("11222333000182")).isFalse();
        assertThat(Documentos.cnpjValido("11222333000191")).isFalse();
        assertThat(Documentos.cnpjValido("00000000000000")).isFalse();
        assertThat(Documentos.cnpjValido("abc")).isFalse();
    }

    @Test
    void documento() {
        DocumentoValidator v = new DocumentoValidator();
        assertThat(v.isValid(null, null)).isTrue();
        assertThat(v.isValid(" ", null)).isTrue();
        assertThat(v.isValid("12345678909", null)).isTrue();
        assertThat(v.isValid("11222333000181", null)).isTrue();
        assertThat(v.isValid("123", null)).isFalse();
    }

    @Test
    void documentoPorTipo() {
        DocumentoPorTipoValidator v = new DocumentoPorTipoValidator();
        assertThat(v.isValid(new Doc(null, null), null)).isTrue();
        assertThat(v.isValid(new Doc("CPF", null), null)).isFalse();
        assertThat(v.isValid(new Doc("CPF", "12345678909"), null)).isTrue();
        assertThat(v.isValid(new Doc("CNPJ", "11222333000181"), null)).isTrue();
        assertThat(v.isValid(new Doc("CNPJ", "12345678909"), null)).isFalse();
        assertThat(v.isValid(new Doc(null, "12345678909"), null)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ABC1234", "abc1d23", "ABC1D23"})
    void placaValida(String placa) {
        assertThat(new PlacaValidator().isValid(placa, null)).isTrue();
    }

    @Test
    void placaInvalida() {
        assertThat(new PlacaValidator().isValid(null, null)).isTrue();
        assertThat(new PlacaValidator().isValid("AB12345", null)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"<b>", "javascript:alert(1)", "x' or '1", "a; drop table x", "../etc", "${x}", "#{x}"})
    void textoPerigoso(String valor) {
        assertThat(SafeDtoValidator.seguro(valor)).isFalse();
    }

    @Test
    void safeDto() {
        ConstraintValidatorContext ctx = mock(ConstraintValidatorContext.class, RETURNS_DEEP_STUBS);
        SafeDtoValidator v = new SafeDtoValidator();
        assertThat(v.isValid(new Campos("Rua das Flores, 123", 1), ctx)).isTrue();
        assertThat(v.isValid(new Campos(null, null), ctx)).isTrue();
        assertThat(v.isValid(new Campos("<script>", 1), ctx)).isFalse();
        verify(ctx).disableDefaultConstraintViolation();
    }
}
