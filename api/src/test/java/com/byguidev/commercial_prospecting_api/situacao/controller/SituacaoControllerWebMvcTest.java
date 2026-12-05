package com.byguidev.commercial_prospecting_api.situacao.controller;

import com.byguidev.commercial_prospecting_api.situacao.dto.SituacaoResponseDTO;
import com.byguidev.commercial_prospecting_api.situacao.model.constant.SituacaoCarga;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import com.byguidev.commercial_prospecting_api.situacao.service.SituacaoService;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SituacaoController.class)
class SituacaoControllerWebMvcTest {
    @Autowired
    MockMvc mvc;

    @MockitoBean
    SituacaoService service;

    @Test
    void semCargaDevolve200ComASituacaoENadaMais() throws Exception {
        when(service.consultar()).thenReturn(SituacaoResponseDTO.semCarga());

        mvc.perform(get("/situacao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("SEM_CARGA"))
                .andExpect(jsonPath("$.competencia").doesNotExist())
                .andExpect(jsonPath("$.registros").doesNotExist());
    }

    @Test
    void cargaConcluidaDevolveOsCamposEsperadosESomenteEles() throws Exception {
        var registros = new TreeMap<>(Map.of("empresas", 66L, "cnaes", 1359L));
        when(service.consultar()).thenReturn(new SituacaoResponseDTO(SituacaoCarga.CONCLUIDA, "2026-11",
                OffsetDateTime.parse("2026-11-20T02:00:12-03:00"), OffsetDateTime.parse("2026-11-20T05:41:37-03:00"),
                registros, List.of("idx_socio_cnpj_basico")));

        mvc.perform(get("/situacao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("CONCLUIDA"))
                .andExpect(jsonPath("$.competencia").value("2026-11"))
                .andExpect(jsonPath("$.registros.empresas").value(66))
                .andExpect(jsonPath("$.registros.cnaes").value(1359))
                // RN09.1: nada além destes campos (sem assinatura dos arquivos, caminhos nem dados de conexão)
                .andExpect(jsonPath("$.indicesAusentes[0]").value("idx_socio_cnpj_basico"))
                .andExpect(jsonPath("$.length()").value(6));
    }

    @Test
    void cargaIncompletaDevolve200() throws Exception {
        when(service.consultar()).thenReturn(new SituacaoResponseDTO(SituacaoCarga.INCOMPLETA, "2026-11",
                OffsetDateTime.parse("2026-11-20T02:00:12-03:00"), null, null, null));

        mvc.perform(get("/situacao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("INCOMPLETA"))
                .andExpect(jsonPath("$.conclusaoCarga").doesNotExist());
    }

    // RNF04: a rota só lê
    @Test
    void naoAceitaEscrita() throws Exception {
        mvc.perform(post("/situacao")).andExpect(status().is4xxClientError());
        mvc.perform(delete("/situacao")).andExpect(status().is4xxClientError());
    }
}
