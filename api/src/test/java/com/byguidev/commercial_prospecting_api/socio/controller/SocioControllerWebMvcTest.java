package com.byguidev.commercial_prospecting_api.socio.controller;

import com.byguidev.commercial_prospecting_api.compartilhado.exception.ParametroInvalidoException;
import com.byguidev.commercial_prospecting_api.compartilhado.exception.RecursoNaoEncontradoException;
import com.byguidev.commercial_prospecting_api.dominio.dto.CodigoDescricao;
import com.byguidev.commercial_prospecting_api.socio.dto.SocioResponseDTO;
import com.byguidev.commercial_prospecting_api.socio.service.SocioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// sobe só a camada web (controller + handler de erros) com o service mockado,
// para conferir a ligação do cnpj básico no caminho e o corpo dos erros.
@WebMvcTest(SocioController.class)
class SocioControllerWebMvcTest {
    @Autowired
    MockMvc mvc;

    @MockitoBean
    SocioService service;

    private static String url(String cnpjBasico) {
        return "/empresas/" + cnpjBasico + "/socios";
    }

    @Test
    void cnpjBasicoNoCaminhoChegaAoService() throws Exception {
        var socio = new SocioResponseDTO(new CodigoDescricao("2", "Pessoa física"), "FULANO", "***123456**",
                new CodigoDescricao("49", "Sócio-Administrador"), null, null, null, null);
        when(service.listarSocios("11222333")).thenReturn(List.of(socio));

        mvc.perform(get(url("11222333")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nomeSocioRazaoSocial").value("FULANO"))
                .andExpect(jsonPath("$[0].cpfCnpjSocio").value("***123456**"))
                .andExpect(jsonPath("$[0].identificadorSocio.descricao").value("Pessoa física"))
                .andExpect(jsonPath("$[0].qualificacaoSocio.codigo").value("49"))
                .andExpect(jsonPath("$[0].representanteLegal").isEmpty());
    }

    @Test
    void empresaSemSociosDevolveListaVazia() throws Exception {
        when(service.listarSocios(any())).thenReturn(List.of());

        mvc.perform(get(url("11222333")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void cnpjBasicoInvalidoDevolve400() throws Exception {
        when(service.listarSocios(any()))
                .thenThrow(new ParametroInvalidoException("cnpjBasico", "cnpj básico deve ter 8 caracteres, sem máscara"));

        mvc.perform(get(url("11.222.333")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[?(@.campo == 'cnpjBasico')].mensagem").value("cnpj básico deve ter 8 caracteres, sem máscara"));
    }

    @Test
    void cnpjBasicoForaDaBaseDevolve404() throws Exception {
        when(service.listarSocios(any()))
                .thenThrow(new RecursoNaoEncontradoException("cnpjBasico", "cnpj básico não encontrado na base"));

        mvc.perform(get(url("11222333")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erros[?(@.campo == 'cnpjBasico')].mensagem").value("cnpj básico não encontrado na base"));
    }
}
