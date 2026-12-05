package com.byguidev.commercial_prospecting_api.estabelecimento.repository;

import com.byguidev.commercial_prospecting_api.estabelecimento.model.Estabelecimento;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.hibernate.jpa.HibernateHints;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.query.QueryUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

public class EstabelecimentoExportacaoRepositoryImpl implements EstabelecimentoExportacaoRepository {
    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public boolean excedeLimite(Specification<Estabelecimento> spec, int limite) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Object> consulta = cb.createQuery(Object.class);
        Root<Estabelecimento> root = consulta.from(Estabelecimento.class);
        consulta.select(root.get("id"));
        aplicar(spec, root, consulta, cb);
        // sem ordem: o banco para de procurar assim que acha o limite + 1
        return entityManager.createQuery(consulta).setMaxResults(limite + 1).getResultList().size() > limite;
    }

    @Override
    public void paraCadaLote(Specification<Estabelecimento> spec, Sort ordem, int tamanhoLote,
                             Consumer<List<Estabelecimento>> consumidor) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Estabelecimento> consulta = cb.createQuery(Estabelecimento.class);
        Root<Estabelecimento> root = consulta.from(Estabelecimento.class);
        consulta.select(root);
        aplicar(spec, root, consulta, cb);
        consulta.orderBy(QueryUtils.toOrders(ordem, root, cb));

        // fetch size faz o driver usar cursor; somente leitura dispensa a cópia de cada entidade para a conferência
        // de alterações. o resultado é lido por inteiro de um stream único, entregue em lotes
        try (Stream<Estabelecimento> linhas = entityManager.createQuery(consulta)
                .setHint(HibernateHints.HINT_FETCH_SIZE, tamanhoLote)
                .setHint(HibernateHints.HINT_READ_ONLY, true)
                .getResultStream()) {
            List<Estabelecimento> lote = new ArrayList<>(tamanhoLote);
            var iterador = linhas.iterator();
            while (iterador.hasNext()) {
                lote.add(iterador.next());
                if (lote.size() == tamanhoLote) {
                    entregar(lote, consumidor);
                }
            }
            if (!lote.isEmpty()) {
                entregar(lote, consumidor);
            }
        }
    }

    private void entregar(List<Estabelecimento> lote, Consumer<List<Estabelecimento>> consumidor) {
        consumidor.accept(List.copyOf(lote));
        lote.clear();
        entityManager.clear();
    }

    private static void aplicar(Specification<Estabelecimento> spec, Root<Estabelecimento> root,
                                CriteriaQuery<?> consulta, CriteriaBuilder cb) {
        Predicate predicado = spec.toPredicate(root, consulta, cb);
        if (predicado != null) {
            consulta.where(predicado);
        }
    }
}
