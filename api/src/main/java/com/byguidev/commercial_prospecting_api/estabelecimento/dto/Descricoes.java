package com.byguidev.commercial_prospecting_api.estabelecimento.dto;

import java.util.Map;

// descrições das tabelas de domínio usadas pelos estabelecimentos de uma resposta, indexadas pelo código.
// natureza e qualificação do responsável são da empresa e ficam no EmpresaService
public record Descricoes(
        Map<String, String> cnaes,
        Map<String, String> motivos,
        Map<String, String> municipios,
        Map<String, String> paises
) {
    public static final Descricoes NENHUMA = new Descricoes(Map.of(), Map.of(), Map.of(), Map.of());
}
