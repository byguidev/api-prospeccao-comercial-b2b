package com.byguidev.commercial_prospecting_api.situacao.dto;

import com.byguidev.commercial_prospecting_api.situacao.model.constant.SituacaoCarga;
import com.byguidev.commercial_prospecting_api.situacao.repository.EstadoCarga;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SituacaoResponseDTOTest {
    private static final OffsetDateTime INICIO = OffsetDateTime.parse("2026-11-20T02:00:12-03:00");
    private static final OffsetDateTime FIM = OffsetDateTime.parse("2026-11-20T05:41:37-03:00");

    @Test
    void semCargaSoTemASituacao() {
        var dto = SituacaoResponseDTO.semCarga();

        assertEquals(SituacaoCarga.SEM_CARGA, dto.situacao());
        assertNull(dto.competencia());
        assertNull(dto.inicioCarga());
        assertNull(dto.conclusaoCarga());
        assertNull(dto.registros());
    }

    @Test
    void cargaEmAndamentoOuInterrompidaEhIncompletaSemConclusaoNemRegistros() {
        var dto = SituacaoResponseDTO.de(new EstadoCarga("2026-11", "carregando", INICIO, null, new TreeMap<>()));

        assertEquals(SituacaoCarga.INCOMPLETA, dto.situacao());
        assertEquals("2026-11", dto.competencia());
        assertEquals(INICIO, dto.inicioCarga());
        assertNull(dto.conclusaoCarga());
        assertNull(dto.registros());
    }

    @Test
    void statusDesconhecidoTambemEhIncompleta() {
        var dto = SituacaoResponseDTO.de(new EstadoCarga("2026-11", "qualquer-coisa", INICIO, FIM, new TreeMap<>()));

        assertEquals(SituacaoCarga.INCOMPLETA, dto.situacao());
        assertNull(dto.conclusaoCarga());
    }

    @Test
    void cargaConcluidaTrazCompetenciaDatasERegistros() {
        var registros = new TreeMap<>(Map.of("empresas", 66L, "cnaes", 1359L));

        var dto = SituacaoResponseDTO.de(new EstadoCarga("2026-11", "concluida", INICIO, FIM, registros));

        assertEquals(SituacaoCarga.CONCLUIDA, dto.situacao());
        assertEquals("2026-11", dto.competencia());
        assertEquals(INICIO, dto.inicioCarga());
        assertEquals(FIM, dto.conclusaoCarga());
        assertEquals(registros, dto.registros());
    }

    @Test
    void concluidaAntesDaTabelaDeContagensTemRegistrosNulos() {
        var dto = SituacaoResponseDTO.de(new EstadoCarga("2026-11", "concluida", INICIO, FIM, new TreeMap<>()));

        assertEquals(SituacaoCarga.CONCLUIDA, dto.situacao());
        assertNull(dto.registros());
    }
}
