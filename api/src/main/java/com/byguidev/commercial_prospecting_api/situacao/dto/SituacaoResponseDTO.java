package com.byguidev.commercial_prospecting_api.situacao.dto;

import com.byguidev.commercial_prospecting_api.situacao.model.constant.SituacaoCarga;
import com.byguidev.commercial_prospecting_api.situacao.repository.EstadoCarga;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

// situação da base (RF09). só traz o que o administrador precisa: nada de caminhos, dados de conexão nem a assinatura
// dos arquivos (RN09.1). o que não se aplica à situação sai nulo. indicesAusentes só é conferido numa carga concluída:
// durante a carga os índices das tabelas grandes são retirados de propósito (RN08.5)
public record SituacaoResponseDTO(
        SituacaoCarga situacao,
        String competencia,
        OffsetDateTime inicioCarga,
        OffsetDateTime conclusaoCarga,
        Map<String, Long> registros,
        List<String> indicesAusentes
) {
    public static SituacaoResponseDTO semCarga() {
        return new SituacaoResponseDTO(SituacaoCarga.SEM_CARGA, null, null, null, null, null);
    }

    public static SituacaoResponseDTO de(EstadoCarga estado) {
        return de(estado, List.of());
    }

    public static SituacaoResponseDTO de(EstadoCarga estado, List<String> indicesAusentes) {
        if (!estado.concluida()) {
            return new SituacaoResponseDTO(SituacaoCarga.INCOMPLETA, estado.competencia(), estado.iniciadoEm(), null, null, null);
        }
        Map<String, Long> registros = estado.registros() == null || estado.registros().isEmpty() ? null : estado.registros();
        return new SituacaoResponseDTO(SituacaoCarga.CONCLUIDA, estado.competencia(), estado.iniciadoEm(),
                estado.concluidoEm(), registros, indicesAusentes == null ? List.of() : List.copyOf(indicesAusentes));
    }
}
