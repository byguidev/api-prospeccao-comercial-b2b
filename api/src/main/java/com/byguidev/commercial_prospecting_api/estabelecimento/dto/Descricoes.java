package com.byguidev.commercial_prospecting_api.estabelecimento.dto;

import java.util.Map;

// descrições das tabelas de domínio usadas numa página de resultados, indexadas pelo código
public record Descricoes(
        Map<String, String> cnaes,
        Map<String, String> motivos,
        Map<String, String> municipios,
        Map<String, String> naturezas,
        Map<String, String> paises,
        Map<String, String> qualificacoes
) {
    public static final Descricoes NENHUMA = new Descricoes(Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of());
}
