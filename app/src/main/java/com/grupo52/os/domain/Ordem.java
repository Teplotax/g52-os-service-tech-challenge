package com.grupo52.os.domain;

import com.grupo52.os.domain.enums.Complexidade;
import com.grupo52.os.domain.enums.Status;
import com.grupo52.os.exception.InvalidStatusChangeException;
import com.grupo52.os.exception.InvalidStatusException;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.grupo52.os.domain.enums.Status.*;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Ordem {

    // tabela da fase 3 com o AGUARDANDO_PAGAMENTO da saga (docs/arquitetura/saga.md)
    private static final Map<Status, Set<Status>> TRANSICOES = Map.ofEntries(
            Map.entry(RECEBIDA, Set.of(EM_DIAGNOSTICO, CANCELADA)),
            Map.entry(EM_DIAGNOSTICO, Set.of(AGUARDANDO_APROVACAO, CANCELADA)),
            Map.entry(AGUARDANDO_APROVACAO, Set.of(AGUARDANDO_AQUISICAO, AGUARDANDO_PAGAMENTO, CANCELADA)),
            Map.entry(AGUARDANDO_AQUISICAO, Set.of(AGUARDANDO_PAGAMENTO, CANCELADA)),
            Map.entry(AGUARDANDO_PAGAMENTO, Set.of(APROVADA, CANCELADA)),
            Map.entry(APROVADA, Set.of(EM_EXECUCAO, CANCELADA)),
            Map.entry(EM_EXECUCAO, Set.of(FINALIZADA, CANCELADA)),
            Map.entry(FINALIZADA, Set.of(ENTREGUE)),
            Map.entry(ENTREGUE, Set.of()),
            Map.entry(CANCELADA, Set.of(DEVOLVIDO)),
            Map.entry(DEVOLVIDO, Set.of())
    );

    private Long id;
    private Status status;
    private Cliente cliente;
    private Veiculo veiculo;
    private Complexidade complexidade;
    private String sintomas;
    private String tagChave;
    private BigDecimal valorOrcamento;
    private BigDecimal valorAprovado;
    private LocalDateTime criadaEm;

    @Builder.Default
    private List<StatusChange> historico = new ArrayList<>();

    public static Ordem nova(Cliente cliente, Veiculo veiculo, String sintomas, String tagChave) {
        Ordem os = Ordem.builder()
                .cliente(cliente)
                .veiculo(veiculo)
                .sintomas(sintomas)
                .tagChave(tagChave)
                .criadaEm(LocalDateTime.now())
                .build();
        os.registrar(RECEBIDA);
        return os;
    }

    public void alterarStatus(Status novo) throws InvalidStatusChangeException {
        if (!TRANSICOES.get(status).contains(novo)) {
            throw new InvalidStatusChangeException(
                    "Mudança de status não permitida, a ordem de serviço não pode mudar de '" + status + "' para '" + novo + "'");
        }
        registrar(novo);
    }

    // só muda se ainda não estiver lá; a saga usa para tolerar resposta que chega antes da anterior
    public void mover(Status alvo) throws InvalidStatusChangeException {
        if (status != alvo) alterarStatus(alvo);
    }

    // cópias dos valores do billing
    public void registrarOrcamento(BigDecimal valor) {
        valorOrcamento = valor;
    }

    public void registrarAprovacao(BigDecimal valor) {
        valorAprovado = valor;
    }

    // finalizada vai para o cliente; cancelada devolve o veículo sem o serviço
    public void entregar() throws InvalidStatusChangeException, InvalidStatusException {
        if (status != FINALIZADA && status != CANCELADA) {
            throw new InvalidStatusException(
                    "Entrega não permitida para OS no status '" + status + "'. Status esperado: FINALIZADA ou CANCELADA");
        }
        alterarStatus(status == FINALIZADA ? ENTREGUE : DEVOLVIDO);
        tagChave = null;
    }

    private void registrar(Status novo) {
        status = novo;
        historico.add(StatusChange.builder().status(novo).createdAt(LocalDateTime.now()).build());
    }
}
