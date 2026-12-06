package com.grupo52.os.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.grupo52.os.domain.Ordem;
import com.grupo52.os.domain.StatusChange;
import com.grupo52.os.domain.enums.Complexidade;
import com.grupo52.os.domain.enums.Status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record OrdemResponse(Long id, Status status, Complexidade complexidade, Long clienteId,
                            String clienteNomeSocial, String clienteDocumento, Long veiculoId, String veiculoPlaca,
                            String sintomas, String tagChave, BigDecimal valorOrcamento, BigDecimal valorAprovado,
                            LocalDateTime criadaEm, List<HistoricoResponse> historico) {

    public record HistoricoResponse(Status status, LocalDateTime createdAt) {
        static HistoricoResponse fromDomain(StatusChange s) {
            return new HistoricoResponse(s.getStatus(), s.getCreatedAt());
        }
    }

    // listagem vem sem o histórico
    public static OrdemResponse resumo(Ordem os) {
        return of(os, null);
    }

    public static OrdemResponse detalhe(Ordem os) {
        return of(os, os.getHistorico().stream().map(HistoricoResponse::fromDomain).toList());
    }

    private static OrdemResponse of(Ordem os, List<HistoricoResponse> historico) {
        return new OrdemResponse(os.getId(), os.getStatus(), os.getComplexidade(), os.getCliente().getId(),
                os.getCliente().getNomeSocial(), os.getCliente().getDocumento(), os.getVeiculo().getId(),
                os.getVeiculo().getPlaca(), os.getSintomas(), os.getTagChave(), os.getValorOrcamento(),
                os.getValorAprovado(), os.getCriadaEm(), historico);
    }
}
