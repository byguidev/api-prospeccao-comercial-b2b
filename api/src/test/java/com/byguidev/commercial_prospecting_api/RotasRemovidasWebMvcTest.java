package com.byguidev.commercial_prospecting_api;

import com.byguidev.commercial_prospecting_api.dominio.service.DominioService;
import com.byguidev.commercial_prospecting_api.empresa.service.EmpresaService;
import com.byguidev.commercial_prospecting_api.estabelecimento.service.EstabelecimentoService;
import com.byguidev.commercial_prospecting_api.situacao.service.SituacaoService;
import com.byguidev.commercial_prospecting_api.socio.service.SocioService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// sem controller indicado, a fatia web sobe todos os controllers da aplicação. assim o 404 prova que nenhum
// deles mapeia mais as rotas antigas (com um controller só, o 404 sairia de qualquer jeito).
// controller novo com dependências novas exige o @MockitoBean correspondente aqui.
@WebMvcTest
class RotasRemovidasWebMvcTest {
    @Autowired
    MockMvc mvc;

    @MockitoBean
    EstabelecimentoService estabelecimentoService;

    @MockitoBean
    EmpresaService empresaService;

    @MockitoBean
    SocioService socioService;

    @MockitoBean
    DominioService dominioService;

    @MockitoBean
    SituacaoService situacaoService;

    // /empresas listava a tabela inteira sem paginação e /socios/{cnpj} virou /empresas/{cnpjBasico}/socios
    @ParameterizedTest
    @ValueSource(strings = {"/empresas", "/socios/11222333000181"})
    void rotaAntigaDevolve404(String rota) throws Exception {
        mvc.perform(get(rota)).andExpect(status().isNotFound());
    }
}
