package com.byguidev.commercial_prospecting_api.empresa.controller;

import com.byguidev.commercial_prospecting_api.compartilhado.exception.ParametroInvalidoException;
import com.byguidev.commercial_prospecting_api.compartilhado.exception.RecursoNaoEncontradoException;
import com.byguidev.commercial_prospecting_api.dominio.dto.CodigoDescricao;
import com.byguidev.commercial_prospecting_api.empresa.dto.EmpresaResponseDTO;
import com.byguidev.commercial_prospecting_api.empresa.service.EmpresaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// sobe só a camada web (controller + handler de erros) com o service mockado,
// para conferir a ligação do cnpj básico no caminho e o corpo dos erros.
@WebMvcTest(EmpresaController.class)
class EmpresaControllerWebMvcTest {
    private static final String URL = "/empresas/";

    @Autowired
    MockMvc mvc;

    @MockitoBean
    EmpresaService service;

    @Test
    void cnpjBasicoNoCaminhoDevolveAEmpresa() throws Exception {
        var dto = new EmpresaResponseDTO("11222333", "ACME LTDA", null, null, 10000.0,
                new CodigoDescricao("01", "Microempresa"), null, null);
        when(service.consultarPorCnpjBasico("11222333")).thenReturn(dto);

        mvc.perform(get(URL + "11222333"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cnpjBasico").value("11222333"))
                .andExpect(jsonPath("$.razaoSocial").value("ACME LTDA"))
                .andExpect(jsonPath("$.porteEmpresa.descricao").value("Microempresa"))
                .andExpect(jsonPath("$.simples").isEmpty());
    }

    @Test
    void cnpjBasicoInvalidoDevolve400() throws Exception {
        when(service.consultarPorCnpjBasico(any()))
                .thenThrow(new ParametroInvalidoException("cnpjBasico", "cnpj básico deve ter 8 caracteres, sem máscara"));

        mvc.perform(get(URL + "11.222.333"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[?(@.campo == 'cnpjBasico')].mensagem").value("cnpj básico deve ter 8 caracteres, sem máscara"));
    }

    @Test
    void cnpjBasicoForaDaBaseDevolve404() throws Exception {
        when(service.consultarPorCnpjBasico(any()))
                .thenThrow(new RecursoNaoEncontradoException("cnpjBasico", "cnpj básico não encontrado na base"));

        mvc.perform(get(URL + "11222333"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erros[?(@.campo == 'cnpjBasico')].mensagem").value("cnpj básico não encontrado na base"));
    }
}
