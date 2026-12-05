package com.byguidev.commercial_prospecting_api.situacao.service;

import com.byguidev.commercial_prospecting_api.situacao.model.constant.SituacaoCarga;
import com.byguidev.commercial_prospecting_api.situacao.repository.EstadoCarga;
import com.byguidev.commercial_prospecting_api.situacao.repository.EstadoCargaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SituacaoServiceTest {
    @Mock
    EstadoCargaRepository repository;

    @InjectMocks
    SituacaoService service;

    // aceite: banco sem nenhuma carga (as tabelas de controle não existem ou estão vazias) -> sem dados, sem erro
    @Test
    void baseSemCargaInformaQueNaoHaDados() {
        when(repository.buscar()).thenReturn(Optional.empty());

        var situacao = service.consultar();

        assertEquals(SituacaoCarga.SEM_CARGA, situacao.situacao());
        assertNull(situacao.competencia());
        assertNull(situacao.registros());
    }

    // aceite: banco carregado -> competência, data da carga e contagem por tabela
    @Test
    void baseCarregadaTrazCompetenciaDataEContagemPorTabela() {
        var inicio = OffsetDateTime.parse("2026-11-20T02:00:12-03:00");
        var fim = OffsetDateTime.parse("2026-11-20T05:41:37-03:00");
        var registros = new TreeMap<>(Map.of("empresas", 66_000_000L, "estabelecimentos", 70_000_000L));
        when(repository.buscar()).thenReturn(Optional.of(new EstadoCarga("2026-11", "concluida", inicio, fim, registros)));
        when(repository.indicesAusentes()).thenReturn(List.of());

        var situacao = service.consultar();

        assertEquals(SituacaoCarga.CONCLUIDA, situacao.situacao());
        assertEquals("2026-11", situacao.competencia());
        assertEquals(fim, situacao.conclusaoCarga());
        assertEquals(registros, situacao.registros());
    }

    @Test
    void cargaEmCursoEhIncompleta() {
        var inicio = OffsetDateTime.parse("2026-11-20T02:00:12-03:00");
        when(repository.buscar()).thenReturn(Optional.of(new EstadoCarga("2026-11", "carregando", inicio, null, new TreeMap<>())));

        var situacao = service.consultar();

        assertEquals(SituacaoCarga.INCOMPLETA, situacao.situacao());
        assertNull(situacao.registros());
    }

    // RN09.4: um índice de busca que falta no banco aparece na situação da carga concluída
    @Test
    void cargaConcluidaApontaOsIndicesAusentes() {
        var inicio = OffsetDateTime.parse("2026-11-20T02:00:12-03:00");
        when(repository.buscar()).thenReturn(Optional.of(new EstadoCarga("2026-11", "concluida", inicio, inicio, new TreeMap<>())));
        when(repository.indicesAusentes()).thenReturn(List.of("idx_socio_cnpj_basico"));

        assertEquals(List.of("idx_socio_cnpj_basico"), service.consultar().indicesAusentes());
    }

    // durante a carga os índices são retirados de propósito (RN08.5): não são conferidos
    @Test
    void cargaIncompletaNaoConfereIndices() {
        var inicio = OffsetDateTime.parse("2026-11-20T02:00:12-03:00");
        when(repository.buscar()).thenReturn(Optional.of(new EstadoCarga("2026-11", "carregando", inicio, null, new TreeMap<>())));

        assertNull(service.consultar().indicesAusentes());
        org.mockito.Mockito.verify(repository, org.mockito.Mockito.never()).indicesAusentes();
    }

    // ao subir, um banco fora do ar não pode impedir a API de subir
    @Test
    void avisoAoSubirNaoLancaComBancoForaDoAr() {
        when(repository.buscar()).thenThrow(new IllegalStateException("sem conexão"));

        service.avisarIndicesAusentes();
    }
}
