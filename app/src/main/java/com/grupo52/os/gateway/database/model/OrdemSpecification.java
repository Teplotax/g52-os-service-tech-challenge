package com.grupo52.os.gateway.database.model;

import com.grupo52.os.domain.FiltroOrdem;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class OrdemSpecification {

    private OrdemSpecification() {}

    // datas inteiras: dataFim inclui o dia todo
    public static Specification<OrdemDatabase> filtros(FiltroOrdem f) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.placa() != null && !f.placa().isBlank()) {
                p.add(cb.equal(cb.upper(root.get("veiculo").get("placa")), f.placa().toUpperCase()));
            }
            if (f.documentoCliente() != null && !f.documentoCliente().isBlank()) {
                p.add(cb.equal(root.get("cliente").get("documento"), f.documentoCliente()));
            }
            if (f.status() != null) p.add(cb.equal(root.get("status"), f.status()));
            if (f.complexidade() != null) p.add(cb.equal(root.get("complexidade"), f.complexidade()));
            if (f.dataInicio() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<LocalDateTime>get("criadaEm"), f.dataInicio().atStartOfDay()));
            }
            if (f.dataFim() != null) {
                p.add(cb.lessThan(root.<LocalDateTime>get("criadaEm"), f.dataFim().plusDays(1).atStartOfDay()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }
}
