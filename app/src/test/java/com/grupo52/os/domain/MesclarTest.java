package com.grupo52.os.domain;

import com.grupo52.os.domain.enums.TipoDocumento;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MesclarTest {

    @Test
    void clienteSemEnderecoRecebeONovo() {
        Cliente atual = Cliente.builder().id(1L).nome("A").tipoDocumento(TipoDocumento.CPF).documento("1").build();
        Endereco end = new Endereco("R", "1", null, "B", "C", "SC", "89010000");

        Cliente novo = atual.mesclar(Cliente.builder().endereco(end).build());

        assertThat(novo.getEndereco()).isSameAs(end);
        assertThat(novo.getNome()).isEqualTo("A");
        assertThat(novo.isAtivo()).isTrue();
    }

    @Test
    void enderecoParcial() {
        Endereco atual = new Endereco("R", "1", "ap", "B", "C", "SC", "89010000");
        assertThat(atual.mesclar(null)).isSameAs(atual);
        Endereco novo = atual.mesclar(new Endereco(null, "2", null, null, null, "PR", null));
        assertThat(novo.getNumero()).isEqualTo("2");
        assertThat(novo.getUf()).isEqualTo("PR");
        assertThat(novo.getComplemento()).isEqualTo("ap");
    }

    @Test
    void veiculoParcial() {
        Veiculo atual = new Veiculo(1L, "ABC1234", "Azul", 2020, new Modelo(1L, "M", null), 5L);
        Veiculo novo = atual.mesclar(Veiculo.builder().cor("Verde").build());
        assertThat(novo.getCor()).isEqualTo("Verde");
        assertThat(novo.getPlaca()).isEqualTo("ABC1234");
        assertThat(novo.getClienteId()).isEqualTo(5L);
        assertThat(novo.getId()).isEqualTo(1L);
    }
}
