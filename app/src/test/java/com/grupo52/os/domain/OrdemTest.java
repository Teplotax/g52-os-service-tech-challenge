package com.grupo52.os.domain;

import com.grupo52.os.domain.enums.Status;
import com.grupo52.os.exception.InvalidStatusChangeException;
import com.grupo52.os.exception.InvalidStatusException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.grupo52.os.domain.enums.Status.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrdemTest {

    private static Ordem nova() {
        return Ordem.nova(Cliente.builder().id(1L).build(), Veiculo.builder().id(2L).build(), "barulho", "T-1");
    }

    private static Ordem em(Status... caminho) throws Exception {
        Ordem os = nova();
        for (Status s : caminho) os.alterarStatus(s);
        return os;
    }

    @Test
    void novaComecaRecebida() {
        Ordem os = nova();
        assertThat(os.getStatus()).isEqualTo(RECEBIDA);
        assertThat(os.getHistorico()).extracting(StatusChange::getStatus).containsExactly(RECEBIDA);
        assertThat(os.getCriadaEm()).isNotNull();
    }

    @Test
    void caminhoFelizComPagamento() throws Exception {
        Ordem os = em(EM_DIAGNOSTICO, AGUARDANDO_APROVACAO, AGUARDANDO_AQUISICAO, APROVADA, EM_EXECUCAO,
                FINALIZADA, AGUARDANDO_PAGAMENTO, PAGA);
        os.entregar();
        assertThat(os.getStatus()).isEqualTo(ENTREGUE);
        assertThat(os.getTagChave()).isNull();
        assertThat(os.getHistorico()).hasSize(10);
    }

    @Test
    void transicaoInvalida() {
        assertThatThrownBy(() -> nova().alterarStatus(APROVADA))
                .isInstanceOf(InvalidStatusChangeException.class)
                .hasMessageContaining("'RECEBIDA' para 'APROVADA'");
    }

    @ParameterizedTest
    @EnumSource(value = Status.class, names = {"ENTREGUE", "DEVOLVIDO"})
    void estadosFinaisNaoMudam(Status fim) throws Exception {
        Ordem os = fim == ENTREGUE
                ? em(EM_DIAGNOSTICO, AGUARDANDO_APROVACAO, APROVADA, EM_EXECUCAO, FINALIZADA, AGUARDANDO_PAGAMENTO, PAGA, ENTREGUE)
                : em(CANCELADA, DEVOLVIDO);
        assertThatThrownBy(() -> os.alterarStatus(CANCELADA)).isInstanceOf(InvalidStatusChangeException.class);
    }

    @Test
    void entregaSoDepoisDePagaOuCancelada() throws Exception {
        assertThatThrownBy(() -> nova().entregar()).isInstanceOf(InvalidStatusException.class);
        Ordem pronta = em(EM_DIAGNOSTICO, AGUARDANDO_APROVACAO, APROVADA, EM_EXECUCAO, FINALIZADA);
        assertThatThrownBy(pronta::entregar).isInstanceOf(InvalidStatusException.class);
        Ordem cancelada = em(CANCELADA);
        cancelada.entregar();
        assertThat(cancelada.getStatus()).isEqualTo(DEVOLVIDO);
    }
}
