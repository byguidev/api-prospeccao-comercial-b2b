package com.byguidev.commercial_prospecting_api.situacao.repository;

import java.util.List;

// índices que o data/scripts/indices.sql cria para as buscas da API (RNF01, RNF03). a situação da base (RN09.4) aponta
// os que faltam no banco. o IndicesDeBuscaTest confere que esta lista e o indices.sql não se desalinham
public final class IndicesDeBusca {
    public static final List<String> ESPERADOS = List.of(
            "idx_estab_uf",
            "idx_estab_municipio",
            "idx_estab_cnae_prin",
            "idx_estab_situacao",
            "idx_estab_dt_inicio",
            "idx_estab_cnae_sec_trgm",
            "idx_estab_cnae_uf_sit",
            "idx_empresa_porte",
            "idx_empresa_natureza",
            "idx_empresa_capital",
            "idx_simples_mei",
            "idx_simples_simples",
            "idx_socio_cnpj_basico"
    );

    private IndicesDeBusca() {
    }
}
