package com.grupo52.os.domain;

import com.grupo52.os.domain.enums.EstadoSaga;
import com.grupo52.os.domain.enums.PassoSaga;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SagaCompensacaoTest {

    private final LocalDateTime agora = LocalDateTime.of(2026, 12, 14, 10, 0);

    private Saga noPasso(PassoSaga passo) {
        Saga s = Saga.iniciar(1L, null, agora);
        s.avancar(passo, agora);
        return s;
    }

    @Test
    void compensacoesDependemDoPasso() {
        assertThat(noPasso(PassoSaga.DIAGNOSTICO).compensacoes()).containsExactly("EncerrarDiagnostico");
        assertThat(noPasso(PassoSaga.APROVACAO).compensacoes()).containsExactly("CancelarOrcamento", "EncerrarDiagnostico");
        assertThat(noPasso(PassoSaga.AQUISICAO).compensacoes()).first().isEqualTo("LiberarReservas");
        assertThat(noPasso(PassoSaga.PAGAMENTO).compensacoes()).hasSize(4).first().isEqualTo("CancelarCobranca");
        assertThat(noPasso(PassoSaga.EXECUCAO).compensacoes())
                .containsExactly("CancelarExecucao", "EstornarPagamento", "LiberarReservas", "CancelarOrcamento");
        assertThat(noPasso(PassoSaga.FIM).compensacoes()).isEmpty();
    }

    @Test
    void confirmaUmaPorVezAteCompensar() {
        Saga s = noPasso(PassoSaga.APROVACAO);
        assertThat(s.confirma("OrcamentoCancelado")).isFalse();
        assertThat(s.compensacaoAtual()).isNull();

        s.compensar(s.compensacoes(), "teste", agora);
        assertThat(s.aceita("OrcamentoAprovado")).isFalse();
        assertThat(s.confirma("DiagnosticoEncerrado")).isFalse();
        assertThat(s.confirma("OrcamentoCancelado")).isTrue();

        s.confirmarCompensacao(agora);
        assertThat(s.compensacaoAtual()).isEqualTo("EncerrarDiagnostico");
        assertThat(s.getEstado()).isEqualTo(EstadoSaga.COMPENSANDO);

        s.confirmarCompensacao(agora);
        assertThat(s.getEstado()).isEqualTo(EstadoSaga.COMPENSADA);
        assertThat(s.compensacaoAtual()).isNull();
        assertThat(s.confirma("DiagnosticoEncerrado")).isFalse();
    }

    @Test
    void cancelarCobrancaAceitaEstorno() {
        Saga s = noPasso(PassoSaga.PAGAMENTO);
        s.compensar(List.of("CancelarCobranca"), "teste", agora);
        assertThat(s.confirma("PagamentoEstornado")).isTrue();
        assertThat(s.confirma("CobrancaCancelada")).isTrue();
        s.compensar(List.of(), "vazia", agora);
        assertThat(s.compensacaoAtual()).isNull();
    }

    @Test
    void motivoDoPrazoPeloPasso() {
        assertThat(noPasso(PassoSaga.APROVACAO).motivoDoPrazo()).isEqualTo("Prazo de aprovação vencido");
        assertThat(noPasso(PassoSaga.DIAGNOSTICO).motivoDoPrazo()).isEqualTo("Prazo vencido");
    }
}
