package com.grupo52.os.usecase;

import com.grupo52.os.config.SagaProperties;
import com.grupo52.os.domain.Ordem;
import com.grupo52.os.domain.Saga;
import com.grupo52.os.domain.enums.EstadoSaga;
import com.grupo52.os.domain.enums.TipoEventoSaga;
import com.grupo52.os.dto.comando.Comandos;
import com.grupo52.os.dto.comando.GerarOrcamento;
import com.grupo52.os.dto.comando.IniciarDiagnostico;
import com.grupo52.os.exception.ConflictGatewayException;
import com.grupo52.os.exception.GatewayException;
import com.grupo52.os.exception.NotFoundGatewayException;
import com.grupo52.os.exception.ValidationException;
import com.grupo52.os.gateway.OrdemGateway;
import com.grupo52.os.gateway.SagaGateway;
import com.grupo52.os.messaging.Destino;
import com.grupo52.os.messaging.Outbox;
import com.grupo52.os.messaging.Processadas;
import com.grupo52.os.messaging.Resposta;
import com.grupo52.os.observability.EventosNegocio;
import com.grupo52.os.observability.EventosNegocio.Antes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static com.grupo52.os.domain.enums.PassoSaga.*;
import static com.grupo52.os.domain.enums.Status.*;

// orquestrador da saga (docs/arquitetura/saga.md); comandos saem pela outbox na mesma transação da mudança
@Slf4j
@Service
@RequiredArgsConstructor
public class SagaUseCase {

    private final SagaGateway sagaGateway;
    private final OrdemGateway ordemGateway;
    private final Outbox outbox;
    private final Processadas processadas;
    private final ObjectMapper json;
    private final Clock clock;
    private final SagaProperties prazos;

    // passo 1: abre a saga junto com a OS e pede o diagnóstico
    @Transactional(propagation = Propagation.MANDATORY)
    public Saga iniciar(Ordem os) {
        LocalDateTime agora = LocalDateTime.now(clock);
        Saga saga = Saga.iniciar(os.getId(), MDC.get("correlationId"), agora);
        enviar(saga, Destino.EXECUTION, IniciarDiagnostico.TIPO, IniciarDiagnostico.of(os), agora);
        return salvar(saga, "Abertura", null);
    }

    public Saga buscar(Long osId) throws NotFoundGatewayException {
        return sagaGateway.buscarPorOs(osId)
                .orElseThrow(() -> new NotFoundGatewayException("Saga da ordem de serviço não encontrada"));
    }

    // entrega da OS finalizada; não tem o que desfazer, então a saga continua CONCLUIDA
    @Transactional(propagation = Propagation.MANDATORY)
    public void emitirNotaFiscal(Ordem os) {
        Optional<Saga> encontrada = sagaGateway.buscarPorOs(os.getId());
        if (encontrada.isEmpty()) {
            log.warn("OS {} entregue sem saga, nota fiscal não pedida", os.getId());
            return;
        }
        Saga saga = encontrada.get();
        enviar(saga, Destino.BILLING, Comandos.EMITIR_NOTA_FISCAL, Comandos.VAZIO, LocalDateTime.now(clock));
        sagaGateway.salvar(saga);
    }

    // uma resposta por transação: dedup, checagem de passo, status da OS e próximo comando
    @Transactional
    public void responder(Resposta r) {
        processadas.registrar(r);
        Saga saga = sagaGateway.buscarPorOs(r.osId()).orElse(null);
        if (saga == null || (r.sagaId() != null && !saga.getId().toString().equals(r.sagaId()))) {
            log.warn("resposta {} da OS {} sem saga correspondente, descartada", r.type(), r.osId());
            return;
        }
        boolean compensacao = saga.confirma(r.type());
        if (!compensacao && !saga.aceita(r.type())) {
            log.warn("resposta {} fora do passo {} da saga {} ({}), ignorada", r.type(), saga.getPassoAtual(),
                    saga.getId(), saga.getEstado());
            return;
        }
        Ordem os = ordemGateway.buscar(r.osId())
                .orElseThrow(() -> new IllegalStateException("OS " + r.osId() + " da saga " + saga.getId() + " não existe"));
        // cancelada direto, sem passar pela compensação (OS anterior à H7.3)
        if (!compensacao && (os.getStatus() == CANCELADA || os.getStatus() == DEVOLVIDO)) {
            log.warn("resposta {} da OS {} já cancelada, ignorada", r.type(), os.getId());
            return;
        }
        LocalDateTime agora = LocalDateTime.now(clock);
        Antes antes = Antes.de(saga);
        saga.registrar(TipoEventoSaga.RESPOSTA, r.type(), uuid(r.messageId()),
                r.payload() == null ? null : json.writeValueAsString(r.payload()), agora);
        try {
            if (compensacao) confirmarCompensacao(saga, os, agora);
            else aplicar(r, saga, os, agora);
            ordemGateway.salvar(os);
        } catch (GatewayException | ValidationException e) {
            throw new IllegalStateException("resposta " + r.type() + " não aplicada na OS " + os.getId(), e);
        }
        salvar(saga, r.type(), antes);
    }

    // passos 1 a 10 da tabela de docs/arquitetura/saga.md
    private void aplicar(Resposta r, Saga saga, Ordem os, LocalDateTime agora) throws ValidationException {
        switch (r.type()) {
            case "DiagnosticoIniciado" -> {
                os.mover(EM_DIAGNOSTICO);
                saga.avancar(DIAGNOSTICO, agora);
            }
            case "DiagnosticoConcluido" -> {
                os.mover(EM_DIAGNOSTICO);
                enviar(saga, Destino.BILLING, GerarOrcamento.TIPO,
                        GerarOrcamento.of(os, r.campo("servicos"), r.decimal("precoHora")), agora);
                saga.avancar(GERAR_ORCAMENTO, agora);
            }
            case "OrcamentoGerado" -> {
                os.registrarOrcamento(r.decimal("total"));
                os.mover(AGUARDANDO_APROVACAO);
                saga.aguardar(APROVACAO, agora.plus(prazos.prazoAprovacao()), agora);
            }
            case "OrcamentoAprovado" -> {
                os.mover(AGUARDANDO_APROVACAO);
                os.registrarAprovacao(r.decimal("valor"));
                enviar(saga, Destino.EXECUTION, Comandos.RESERVAR_ITENS,
                        new Comandos.ReservarItens(r.campo("servicos")), agora);
                saga.avancar(RESERVA, agora);
            }
            case "AquisicaoNecessaria" -> {
                os.mover(AGUARDANDO_AQUISICAO);
                saga.aguardar(AQUISICAO, agora.plus(prazos.prazoAquisicao()), agora);
            }
            case "ItensReservados" -> {
                os.mover(APROVADA);
                enviar(saga, Destino.EXECUTION, Comandos.LIBERAR_PARA_EXECUCAO, Comandos.VAZIO, agora);
                saga.avancar(LIBERACAO, agora);
            }
            case "ExecucaoEnfileirada" -> saga.avancar(INICIO_EXECUCAO, agora);
            case "ExecucaoIniciada" -> {
                os.mover(EM_EXECUCAO);
                saga.avancar(EXECUCAO, agora);
            }
            case "ExecucaoFinalizada" -> {
                os.mover(EM_EXECUCAO);
                os.mover(FINALIZADA);
                cobrar(saga, os, agora);
            }
            case "CobrancaCriada" -> {
                os.mover(AGUARDANDO_PAGAMENTO);
                saga.aguardar(PAGAMENTO, agora.plus(prazos.prazoPagamento()), agora);
            }
            case "PagamentoConfirmado" -> {
                os.mover(AGUARDANDO_PAGAMENTO);
                os.mover(PAGA);
                saga.concluir(agora);
            }
            case "CobrancaFalhou" -> {
                log.error("cobrança da OS {} falhou, nova tentativa em {}", os.getId(), prazos.prazoNovaCobranca());
                saga.aguardar(COBRANCA, agora.plus(prazos.prazoNovaCobranca()), agora);
            }
            case "OrcamentoRecusado" -> compensar(saga, saga.compensacoes(), "Orçamento recusado pelo cliente", agora);
            case "AquisicaoRecusada" -> compensar(saga, saga.compensacoes(), "Aquisição de peças recusada", agora);
            default -> {
                // PagamentoRecusado (o mesmo link ainda vale) e NotaFiscalEmitida só ficam no histórico
            }
        }
    }

    // cancelamento pela equipe; false quando não há o que compensar e vale só a regra de status da OS
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean cancelar(Ordem os) throws ConflictGatewayException {
        Optional<Saga> encontrada = sagaGateway.buscarPorOs(os.getId());
        if (encontrada.isEmpty()) return false;
        Saga saga = encontrada.get();
        if (saga.getEstado() == EstadoSaga.COMPENSANDO) {
            throw new ConflictGatewayException("O cancelamento da ordem de serviço já está em andamento");
        }
        if (saga.getEstado() == EstadoSaga.FALHA_COMPENSACAO) {
            throw new ConflictGatewayException("Uma compensação da ordem de serviço falhou e precisa de intervenção");
        }
        if (saga.getEstado() != EstadoSaga.EM_ANDAMENTO || saga.servicoPronto()) return false;
        Antes antes = Antes.de(saga);
        compensar(saga, saga.compensacoes(), "Cancelada pela equipe", LocalDateTime.now(clock));
        salvar(saga, "Cancelamento", antes);
        return true;
    }

    // agendador: espera vencida inicia a compensação ou, com o serviço pronto, outra cobrança;
    // compensação sem confirmação vira FALHA_COMPENSACAO
    @Transactional
    public int vencerPrazos(LocalDateTime agora, int lote) {
        List<Saga> vencidas = sagaGateway.vencidas(agora, lote);
        for (Saga saga : vencidas) {
            Antes antes = Antes.de(saga);
            if (saga.getEstado() == EstadoSaga.COMPENSANDO) {
                log.error("compensação {} da saga {} (OS {}) sem confirmação no prazo, saga em FALHA_COMPENSACAO",
                        saga.compensacaoAtual(), saga.getId(), saga.getOsId());
                saga.falharCompensacao(agora);
            } else if (saga.servicoPronto()) {
                Ordem os = ordemGateway.buscar(saga.getOsId()).orElseThrow();
                log.info("OS {} pronta e sem pagamento, nova cobrança", os.getId());
                cobrar(saga, os, agora);
            } else {
                log.warn("{} na saga {} (OS {}), iniciando a compensação", saga.motivoDoPrazo(), saga.getId(), saga.getOsId());
                compensar(saga, saga.compensacoes(), saga.motivoDoPrazo(), agora);
            }
            salvar(saga, "PrazoVencido", antes);
        }
        return vencidas.size();
    }

    // o evento só sai se a transação gravou
    private Saga salvar(Saga saga, String causa, Antes antes) {
        Saga salva = sagaGateway.salvar(saga);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                EventosNegocio.sagaAvancou(saga, causa, antes);
            }
        });
        return salva;
    }

    private void cobrar(Saga saga, Ordem os, LocalDateTime agora) {
        enviar(saga, Destino.BILLING, Comandos.CRIAR_COBRANCA, new Comandos.CriarCobranca(os.getValorAprovado()), agora);
        saga.avancar(COBRANCA, agora);
    }

    private void compensar(Saga saga, List<String> compensacoes, String motivo, LocalDateTime agora) {
        saga.compensar(compensacoes, motivo, agora);
        enviarCompensacao(saga, agora);
    }

    // uma compensação por vez; a última confirmada cancela a OS
    private void confirmarCompensacao(Saga saga, Ordem os, LocalDateTime agora) throws ValidationException {
        saga.confirmarCompensacao(agora);
        if (saga.getEstado() == EstadoSaga.COMPENSADA) os.mover(CANCELADA);
        else enviarCompensacao(saga, agora);
    }

    private void enviarCompensacao(Saga saga, LocalDateTime agora) {
        String tipo = saga.compensacaoAtual();
        if (tipo == null) return;
        Destino destino = switch (tipo) {
            case Saga.ENCERRAR_DIAGNOSTICO, Saga.LIBERAR_RESERVAS, Saga.CANCELAR_EXECUCAO -> Destino.EXECUTION;
            default -> Destino.BILLING;
        };
        Map<String, Object> payload = Map.of("motivo", saga.getMotivo());
        UUID messageId = outbox.registrar(destino, tipo, saga.getId().toString(), saga.getOsId(),
                saga.getCorrelationId(), payload);
        saga.registrar(TipoEventoSaga.COMPENSACAO, tipo, messageId, json.writeValueAsString(payload), agora);
        saga.esperarConfirmacaoAte(agora.plus(prazos.prazoCompensacao()));
    }

    private void enviar(Saga saga, Destino destino, String tipo, Object payload, LocalDateTime agora) {
        UUID messageId = outbox.registrar(destino, tipo, saga.getId().toString(), saga.getOsId(),
                saga.getCorrelationId(), payload);
        saga.registrar(TipoEventoSaga.COMANDO, tipo, messageId, json.writeValueAsString(payload), agora);
    }

    private static UUID uuid(String valor) {
        try {
            return UUID.fromString(valor);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
