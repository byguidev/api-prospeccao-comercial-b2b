package com.byguidev.commercial_prospecting_api.situacao.repository;

import java.time.OffsetDateTime;
import java.util.Map;

// o que o carregar_banco.py gravou sobre a última carga. "registros" é vazio enquanto a carga não terminou ou quando
// ela foi concluída antes de a tabela carga_contagens existir
public record EstadoCarga(
        String competencia,
        String status,
        OffsetDateTime iniciadoEm,
        OffsetDateTime concluidoEm,
        Map<String, Long> registros
) {
    public static final String STATUS_CONCLUIDA = "concluida";

    public boolean concluida() {
        return STATUS_CONCLUIDA.equals(status);
    }
}
