package com.byguidev.commercial_prospecting_api.situacao.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;

// lê as tabelas de controle da carga (carga_status e carga_contagens). elas são criadas e mantidas pelo
// carregar_banco.py, e não pelas entidades JPA: mapeá-las faria o ddl-auto criá-las sem o DEFAULT now() do script
@Repository
public class EstadoCargaRepository {
    private final JdbcClient jdbc;

    public EstadoCargaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // vazio quando a base nunca recebeu carga: as tabelas de controle ainda não existem ou estão sem linhas
    public Optional<EstadoCarga> buscar() {
        if (!existe("carga_status")) {
            return Optional.empty();
        }
        return jdbc.sql("SELECT competencia, status, iniciado_em, concluido_em FROM carga_status LIMIT 1")
                .query((rs, n) -> new EstadoCarga(
                        rs.getString("competencia"),
                        rs.getString("status"),
                        rs.getObject("iniciado_em", OffsetDateTime.class),
                        rs.getObject("concluido_em", OffsetDateTime.class),
                        new TreeMap<>()))
                .optional()
                .map(estado -> new EstadoCarga(estado.competencia(), estado.status(), estado.iniciadoEm(),
                        estado.concluidoEm(), estado.concluida() ? contagens(estado.competencia()) : new TreeMap<>()));
    }

    // a tabela é mais nova que o status: num banco carregado antes dela existir, as contagens ficam vazias até a
    // próxima execução do carregar_banco.py
    private TreeMap<String, Long> contagens(String competencia) {
        TreeMap<String, Long> contagens = new TreeMap<>();
        if (existe("carga_contagens")) {
            jdbc.sql("SELECT tabela, qtd FROM carga_contagens WHERE competencia = :competencia")
                    .param("competencia", competencia)
                    .query((rs, n) -> {
                        contagens.put(rs.getString("tabela"), rs.getLong("qtd"));
                        return n;
                    })
                    .list();
        }
        return contagens;
    }

    // índices de busca esperados que não existem no banco (RN09.4), na ordem da lista
    public List<String> indicesAusentes() {
        var existentes = new HashSet<>(jdbc.sql("SELECT indexname FROM pg_indexes WHERE schemaname = 'public'")
                .query(String.class)
                .list());
        return IndicesDeBusca.ESPERADOS.stream().filter(nome -> !existentes.contains(nome)).toList();
    }

    private boolean existe(String tabela) {
        return Boolean.TRUE.equals(jdbc.sql("SELECT to_regclass(:nome) IS NOT NULL")
                .param("nome", "public." + tabela)
                .query(Boolean.class)
                .single());
    }
}
