package com.byguidev.commercial_prospecting_api.dominio.controller;

import com.byguidev.commercial_prospecting_api.compartilhado.exception.RecursoNaoEncontradoException;
import com.byguidev.commercial_prospecting_api.dominio.dto.CodigoDescricao;
import com.byguidev.commercial_prospecting_api.dominio.service.DominioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// sobe só a camada web (controller + handler de erros) com o service mockado,
// para conferir a ligação da tabela, da busca e da paginação e o corpo dos erros.
@WebMvcTest(DominioController.class)
class DominioControllerWebMvcTest {
    @Autowired
    MockMvc mvc;

    @MockitoBean
    DominioService service;

    @Test
    void tabelaEBuscaChegamAoServiceERespostaEhUmaFatia() throws Exception {
        when(service.listar(eq("cnaes"), any(), any())).thenReturn(new SliceImpl<>(
                List.of(new CodigoDescricao("4930201", "Transporte rodoviário de carga")), PageRequest.of(0, 20), true));

        mvc.perform(get("/dominios/cnaes").param("busca", "transporte"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo[0].codigo").value("4930201"))
                .andExpect(jsonPath("$.conteudo[0].descricao").value("Transporte rodoviário de carga"))
                .andExpect(jsonPath("$.pagina").value(0))
                .andExpect(jsonPath("$.tamanho").value(20))
                .andExpect(jsonPath("$.temProxima").value(true));

        verify(service).listar(eq("cnaes"), argThat(f -> "transporte".equals(f.busca())), any());
    }

    @Test
    void paginaETamanhoChegamAoService() throws Exception {
        when(service.listar(any(), any(), any())).thenReturn(new SliceImpl<>(List.of(), PageRequest.of(2, 5), false));

        mvc.perform(get("/dominios/municipios").param("page", "2").param("size", "5"))
                .andExpect(status().isOk());

        verify(service).listar(eq("municipios"), any(), argThat(p -> p.page() == 2 && p.size() == 5));
    }

    @Test
    void tabelaInexistenteDevolve404() throws Exception {
        when(service.listar(any(), any(), any()))
                .thenThrow(new RecursoNaoEncontradoException("tabela", "tabela inexistente; use uma de: cnaes, ..."));

        mvc.perform(get("/dominios/empresas"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erros[?(@.campo == 'tabela')]").exists());
    }

    @Test
    void buscaAcimaDe100CaracteresDevolve400() throws Exception {
        mvc.perform(get("/dominios/cnaes").param("busca", "a".repeat(101)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[?(@.campo == 'busca')].mensagem").value("busca deve ter no máximo 100 caracteres"));

        verifyNoInteractions(service);
    }

    @Test
    void paginaNegativaDevolve400() throws Exception {
        mvc.perform(get("/dominios/cnaes").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[?(@.campo == 'page')].mensagem").value("page deve ser >= 0"));
    }

    // RNF04: só leitura
    @Test
    void naoAceitaEscrita() throws Exception {
        mvc.perform(post("/dominios/cnaes")).andExpect(status().isMethodNotAllowed());
    }
}
