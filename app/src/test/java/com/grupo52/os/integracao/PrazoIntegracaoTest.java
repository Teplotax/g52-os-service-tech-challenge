package com.grupo52.os.integracao;

import com.grupo52.os.domain.enums.EstadoSaga;
import com.grupo52.os.usecase.SagaUseCase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// sem a transação do teste: no h2 o SKIP LOCKED pula a linha que a própria sessão travou ao gravar a saga
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class PrazoIntegracaoTest extends SagaIntegracaoBase {

    @Autowired
    private SagaUseCase sagaUseCase;

    @AfterEach
    void limpar() {
        jdbc.update("delete from os.saga_evento");
        jdbc.update("delete from os.saga");
        jdbc.update("delete from os.mensagem_processada");
        jdbc.update("delete from os.outbox where cast(id as varchar) not like '7f1d2c8e-5a1b-4c3a-9b7e-%'");
        jdbc.update("delete from os.status_changes");
        jdbc.update("delete from os.ordens_de_servico");
    }

    // prazo e espera em horas, sem depender do relógio da máquina
    private Duration espera() {
        return Duration.between(saga().getAtualizadoEm(), saga().getPrazo());
    }

    @Test
    void aprovacaoVencidaCompensaEDepoisFalhaSemConfirmacao() throws Exception {
        abrir();
        assertThat(saga().getPrazo()).isNull();
        avancarAte("OrcamentoGerado");
        assertThat(espera()).isEqualTo(Duration.ofHours(72));

        LocalDateTime prazo = saga().getPrazo();
        assertThat(sagaUseCase.vencerPrazos(prazo.minusSeconds(1), 20)).isZero();
        assertThat(sagaUseCase.vencerPrazos(prazo, 20)).isEqualTo(1);

        assertThat(saga().getEstado()).isEqualTo(EstadoSaga.COMPENSANDO);
        assertThat(saga().getMotivo()).isEqualTo("Prazo de aprovação vencido");
        assertThat(comandos("CancelarOrcamento")).singleElement()
                .satisfies(o -> assertThat(o.getCorpo()).contains("Prazo de aprovação vencido"));
        assertThat(espera()).isEqualTo(Duration.ofMinutes(30));
        statusDaOs("AGUARDANDO_APROVACAO");

        // compensação sem resposta: falha e sai da varredura
        assertThat(sagaUseCase.vencerPrazos(saga().getPrazo(), 20)).isEqualTo(1);
        assertThat(saga().getEstado()).isEqualTo(EstadoSaga.FALHA_COMPENSACAO);
        assertThat(saga().getPrazo()).isNull();
        assertThat(sagaUseCase.vencerPrazos(prazo.plusDays(30), 20)).isZero();
        mvc.perform(post("/ordensDeServico/" + osId + "/cancelar")).andExpect(status().isConflict());

        // redrive da dlq: a confirmação chega e a saga continua de onde parou
        responder("OrcamentoCancelado", "{}");
        assertThat(saga().getEstado()).isEqualTo(EstadoSaga.COMPENSANDO);
        assertThat(comandos("EncerrarDiagnostico")).hasSize(1);
        responder("DiagnosticoEncerrado", "{}");
        assertThat(saga().getEstado()).isEqualTo(EstadoSaga.COMPENSADA);
        assertThat(saga().getPrazo()).isNull();
        statusDaOs("CANCELADA");
    }

    @Test
    void aquisicaoTemPrazoProprio() throws Exception {
        abrir();
        avancarAte("OrcamentoAprovado");
        assertThat(saga().getPrazo()).isNull();

        responder("AquisicaoNecessaria", "{}");
        assertThat(espera()).isEqualTo(Duration.ofDays(5));
        responder("ItensReservados", "{}");
        assertThat(saga().getPrazo()).isNull();
    }

    @Test
    void pagamentoVencidoPedeOutraCobrancaSemCancelar() throws Exception {
        abrir();
        avancarAte("CobrancaCriada");
        assertThat(espera()).isEqualTo(Duration.ofHours(24));
        assertThat(comandos("CriarCobranca")).hasSize(1);

        assertThat(sagaUseCase.vencerPrazos(saga().getPrazo(), 20)).isEqualTo(1);
        assertThat(comandos("CriarCobranca")).hasSize(2);
        assertThat(saga().getEstado()).isEqualTo(EstadoSaga.EM_ANDAMENTO);
        assertThat(saga().getPrazo()).isNull();
        statusDaOs("AGUARDANDO_PAGAMENTO");

        responder("CobrancaCriada", "{}");
        assertThat(espera()).isEqualTo(Duration.ofHours(24));
        responder("PagamentoConfirmado", "{}");
        statusDaOs("PAGA");
    }

    @Test
    void cobrancaQueFalhouETentadaDeNovo() throws Exception {
        abrir();
        avancarAte("ExecucaoFinalizada");
        responder("CobrancaFalhou", "{\"motivo\":\"Mercado Pago indisponível\"}");
        statusDaOs("FINALIZADA");
        assertThat(espera()).isEqualTo(Duration.ofMinutes(10));

        sagaUseCase.vencerPrazos(saga().getPrazo(), 20);
        assertThat(comandos("CriarCobranca")).hasSize(2);
        responder("CobrancaCriada", "{}");
        statusDaOs("AGUARDANDO_PAGAMENTO");
    }

    @Test
    void aquisicaoVencidaLiberaAsReservas() throws Exception {
        abrir();
        avancarAte("OrcamentoAprovado");
        responder("AquisicaoNecessaria", "{}");
        sagaUseCase.vencerPrazos(saga().getPrazo(), 20);
        assertThat(saga().getMotivo()).isEqualTo("Prazo de aquisição vencido");
        assertThat(saga().compensacaoAtual()).isEqualTo("LiberarReservas");
    }

    @Test
    void respostaNoPrazoTiraDaVarredura() throws Exception {
        abrir();
        avancarAte("OrcamentoGerado");
        LocalDateTime prazo = saga().getPrazo();
        responder("OrcamentoAprovado", "{\"servicos\":[1]}");
        assertThat(sagaUseCase.vencerPrazos(prazo.plusDays(1), 20)).isZero();
        assertThat(saga().getEstado()).isEqualTo(EstadoSaga.EM_ANDAMENTO);
    }
}
