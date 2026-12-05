package com.byguidev.commercial_prospecting_api.estabelecimento.controller;

import com.byguidev.commercial_prospecting_api.compartilhado.exception.LimiteExportacaoExcedidoException;
import com.byguidev.commercial_prospecting_api.compartilhado.exception.ParametroInvalidoException;
import com.byguidev.commercial_prospecting_api.compartilhado.exception.RecursoNaoEncontradoException;
import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoRequest;
import com.byguidev.commercial_prospecting_api.empresa.model.constant.PorteEmpresa;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.Descricoes;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoFiltroRequest;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoResponseDTO;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.Estabelecimento;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.constant.MatrizFilial;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.constant.SituacaoCadastral;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.embedded.Endereco;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.embedded.EstabelecimentoId;
import com.byguidev.commercial_prospecting_api.estabelecimento.service.EstabelecimentoService;
import com.byguidev.commercial_prospecting_api.simples.model.constant.OpcaoSN;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.hasKey;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// sobe só a camada web (controller + handler de erros) com o service mockado,
// para conferir o que os testes sem Spring não alcançam: ligação dos parâmetros da query e o corpo do 400.
@WebMvcTest(EstabelecimentoController.class)
class EstabelecimentoControllerWebMvcTest {
    private static final String URL = "/estabelecimentos";

    @Autowired
    MockMvc mvc;

    @MockitoBean
    EstabelecimentoService service;

    @BeforeEach
    void setUp() {
        when(service.buscarEstabelecimentos(any(), any())).thenReturn(new SliceImpl<>(List.of()));
    }

    private EstabelecimentoFiltroRequest filtroRecebido() {
        var captor = ArgumentCaptor.forClass(EstabelecimentoFiltroRequest.class);
        verify(service).buscarEstabelecimentos(captor.capture(), any());
        return captor.getValue();
    }

    private PaginacaoRequest paginacaoRecebida() {
        var captor = ArgumentCaptor.forClass(PaginacaoRequest.class);
        verify(service).buscarEstabelecimentos(any(), captor.capture());
        return captor.getValue();
    }

    @Test
    void semParametrosBuscaSoAtivosEPaginacaoVazia() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isOk());

        assertEquals(SituacaoCadastral.ATIVA, filtroRecebido().situacaoCadastral());
        assertEquals(new PaginacaoRequest(null, null), paginacaoRecebida());
    }

    @Test
    void ligaTodosOsFiltrosDaQuery() throws Exception {
        mvc.perform(get(URL)
                        .param("porteEmpresa", "MICROEMPRESA")
                        .param("cnaeFiscalPrincipal", "6201501")
                        .param("uf", "SP")
                        .param("municipio", "7107")
                        .param("situacaoCadastral", "BAIXADA")
                        .param("matrizFilial", "FILIAL")
                        .param("capitalSocialDe", "100.5")
                        .param("capitalSocialAte", "500")
                        .param("dataInicioAtividadeDe", "2019-01-01")
                        .param("dataInicioAtividadeAte", "2020-12-31")
                        .param("opcaoMei", "SIM")
                        .param("opcaoSimples", "NAO")
                        .param("naturezaJuridica", "2062")
                        .param("page", "2")
                        .param("size", "50"))
                .andExpect(status().isOk());

        var f = filtroRecebido();
        assertEquals(PorteEmpresa.MICROEMPRESA, f.porteEmpresa());
        assertEquals("6201501", f.cnaeFiscalPrincipal());
        assertEquals("SP", f.uf());
        assertEquals("7107", f.municipio());
        assertEquals(SituacaoCadastral.BAIXADA, f.situacaoCadastral());
        assertEquals(MatrizFilial.FILIAL, f.matrizFilial());
        assertEquals(100.5, f.capitalSocialDe());
        assertEquals(500.0, f.capitalSocialAte());
        assertEquals(LocalDate.of(2019, 1, 1), f.dataInicioAtividadeDe());
        assertEquals(LocalDate.of(2020, 12, 31), f.dataInicioAtividadeAte());
        assertEquals(OpcaoSN.SIM, f.opcaoMei());
        assertEquals(OpcaoSN.NAO, f.opcaoSimples());
        assertEquals("2062", f.naturezaJuridica());
        assertEquals(new PaginacaoRequest(2, 50), paginacaoRecebida());
    }

    @Test
    void ufEmMinusculasEComEspacosEhNormalizada() throws Exception {
        mvc.perform(get(URL).param("uf", " sp ")).andExpect(status().isOk());

        assertEquals("SP", filtroRecebido().uf());
    }

    @Test
    void cnaesSecundariosSeparadosPorVirgulaViramLista() throws Exception {
        mvc.perform(get(URL).param("cnaeFiscalSecundaria", "6202300,6203100")).andExpect(status().isOk());

        assertEquals(List.of("6202300", "6203100"), filtroRecebido().cnaeFiscalSecundaria());
    }

    @Test
    void cnaesSecundariosComParametroRepetidoViramLista() throws Exception {
        mvc.perform(get(URL).param("cnaeFiscalSecundaria", "6202300").param("cnaeFiscalSecundaria", "6203100"))
                .andExpect(status().isOk());

        assertEquals(List.of("6202300", "6203100"), filtroRecebido().cnaeFiscalSecundaria());
    }

    @Test
    void respondeComAFatiaEOItemSerializado() throws Exception {
        var e = new Estabelecimento();
        e.setId(new EstabelecimentoId("12345678", "0001", "95"));
        e.setIdentificadorMatrizFilial(MatrizFilial.MATRIZ);
        e.setSituacaoCadastral(SituacaoCadastral.ATIVA);
        e.setNomeFantasia("ACME");
        var endereco = new Endereco();
        endereco.setUf("SP");
        endereco.setMunicipio("7107");
        e.setEndereco(endereco);
        e.setCnaeFiscalSecundaria("6202300,6203100");
        var descricoes = new Descricoes(Map.of("6202300", "CONSULTORIA EM TI"), Map.of(), Map.of("7107", "SAO PAULO"),
                Map.of());
        when(service.buscarEstabelecimentos(any(), any()))
                .thenReturn(new SliceImpl<>(List.of(new EstabelecimentoResponseDTO(e, descricoes)), PageRequest.of(1, 20), true));

        mvc.perform(get(URL).param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pagina").value(1))
                .andExpect(jsonPath("$.tamanho").value(20))
                .andExpect(jsonPath("$.temProxima").value(true))
                .andExpect(jsonPath("$.conteudo.length()").value(1))
                .andExpect(jsonPath("$.conteudo[0].cnpjBasico").value("12345678"))
                .andExpect(jsonPath("$.conteudo[0].cnpjOrdem").value("0001"))
                .andExpect(jsonPath("$.conteudo[0].cnpjDv").value("95"))
                .andExpect(jsonPath("$.conteudo[0].empresa").doesNotExist())
                .andExpect(jsonPath("$.conteudo[0].identificadorMatrizFilial.codigo").value("1"))
                .andExpect(jsonPath("$.conteudo[0].identificadorMatrizFilial.descricao").value("Matriz"))
                .andExpect(jsonPath("$.conteudo[0].situacaoCadastral.codigo").value("02"))
                .andExpect(jsonPath("$.conteudo[0].situacaoCadastral.descricao").value("Ativa"))
                .andExpect(jsonPath("$.conteudo[0].nomeFantasia").value("ACME"))
                .andExpect(jsonPath("$.conteudo[0].endereco.uf").value("SP"))
                .andExpect(jsonPath("$.conteudo[0].endereco.municipio.codigo").value("7107"))
                .andExpect(jsonPath("$.conteudo[0].endereco.municipio.descricao").value("SAO PAULO"))
                .andExpect(jsonPath("$.conteudo[0].cnaeFiscalSecundaria[0].codigo").value("6202300"))
                .andExpect(jsonPath("$.conteudo[0].cnaeFiscalSecundaria[0].descricao").value("CONSULTORIA EM TI"))
                // código sem descrição conhecida sai com a chave descricao nula, sem sumir da resposta
                .andExpect(jsonPath("$.conteudo[0].cnaeFiscalSecundaria[1].codigo").value("6203100"))
                .andExpect(jsonPath("$.conteudo[0].cnaeFiscalSecundaria[1].descricao").isEmpty())
                .andExpect(jsonPath("$.conteudo[0].cnaeFiscalSecundaria[1]", hasKey("descricao")))
                // sem código, o campo inteiro é nulo
                .andExpect(jsonPath("$.conteudo[0].cnaeFiscalPrincipal").isEmpty());
    }

    @Test
    void nenhumResultadoDevolveListaVaziaSemErro() throws Exception {
        mvc.perform(get(URL).param("uf", "AC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo.length()").value(0))
                .andExpect(jsonPath("$.temProxima").value(false));
    }

    // o corpo do 400 é um mapa campo -> mensagem; o service não pode ser chamado
    @ParameterizedTest(name = "{0}={1} -> campo {2}")
    @CsvSource({
            "uf,XX,uf",
            "cnaeFiscalPrincipal,123,cnaeFiscalPrincipal",
            "cnaeFiscalSecundaria,6202300;1,'cnaeFiscalSecundaria[1]'",
            "municipio,12,municipio",
            "naturezaJuridica,12a4,naturezaJuridica",
            "capitalSocialDe,0,capitalSocialDe",
            "capitalSocialAte,-5,capitalSocialAte",
            "dataInicioAtividadeDe,2999-01-01,dataInicioAtividadeDe",
            "dataInicioAtividadeAte,2999-01-01,dataInicioAtividadeAte",
            "page,-1,page",
            "size,0,size",
            "porteEmpresa,GIGANTE,porteEmpresa",
            "situacaoCadastral,XYZ,situacaoCadastral",
            "opcaoMei,TALVEZ,opcaoMei",
            "capitalSocialDe,abc,capitalSocialDe",
            "page,abc,page"
    })
    void parametroInvalidoDevolve400ComOCampo(String param, String valor, String campo) throws Exception {
        var requisicao = get(URL);
        for (String v : valor.split(";")) {
            requisicao = requisicao.param(param, v);
        }

        mvc.perform(requisicao)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("PARAMETRO_INVALIDO"))
                .andExpect(jsonPath("$.erros[?(@.campo == '" + campo + "')]").exists());

        verifyNoInteractions(service);
    }

    @Test
    void capitalSocialInvertidoDevolve400() throws Exception {
        mvc.perform(get(URL).param("capitalSocialDe", "500").param("capitalSocialAte", "100"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[?(@.campo == 'capitalSocialValido')].mensagem")
                        .value("capitalSocialAte deve ser maior ou igual a capitalSocialDe"));
    }

    @Test
    void datasInvertidasDevolvem400() throws Exception {
        mvc.perform(get(URL).param("dataInicioAtividadeDe", "2020-01-01").param("dataInicioAtividadeAte", "2019-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[?(@.campo == 'dataInicioAtividadeValida')]").exists());
    }

    @Test
    void variosErrosDosFiltrosVoltamJuntosNoMesmoCorpo() throws Exception {
        mvc.perform(get(URL).param("uf", "XX").param("municipio", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[?(@.campo == 'uf')].mensagem").value("uf inexistente"))
                .andExpect(jsonPath("$.erros[?(@.campo == 'municipio')].mensagem").value("município deve ter 4 dígitos"));

        verify(service, never()).buscarEstabelecimentos(any(), any());
    }

    @Test
    void variosErrosDaPaginacaoVoltamJuntosNoMesmoCorpo() throws Exception {
        mvc.perform(get(URL).param("page", "-1").param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[?(@.campo == 'page')].mensagem").value("page deve ser >= 0"))
                .andExpect(jsonPath("$.erros[?(@.campo == 'size')].mensagem").value("size deve ser >= 1"));
    }

    // comportamento atual: cada @ModelAttribute é validado em separado e o primeiro que falha encerra a requisição.
    // então o erro de página só aparece depois que os filtros são corrigidos.
    @Test
    void erroNosFiltrosEscondeOErroDaPaginacao() throws Exception {
        mvc.perform(get(URL).param("uf", "XX").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[?(@.campo == 'uf')]").exists())
                .andExpect(jsonPath("$.erros[?(@.campo == 'page')]").doesNotExist());
    }

    @Test
    void consultaComCnpjNoCaminhoDevolveOEstabelecimentoSemAEmpresa() throws Exception {
        var estabelecimento = new Estabelecimento();
        estabelecimento.setId(new EstabelecimentoId("11222333", "0001", "81"));
        when(service.consultarPorCnpj("11222333000181"))
                .thenReturn(new EstabelecimentoResponseDTO(estabelecimento, Descricoes.NENHUMA));

        mvc.perform(get(URL + "/11222333000181"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cnpjBasico").value("11222333"))
                .andExpect(jsonPath("$.cnpjOrdem").value("0001"))
                .andExpect(jsonPath("$.cnpjDv").value("81"))
                .andExpect(jsonPath("$.empresa").doesNotExist());
    }

    // a barra da máscara muda a rota: o pedido não casa com nenhum endpoint e nem chega ao service
    @Test
    void consultaComBarraDaMascaraNaoChegaAoService() throws Exception {
        mvc.perform(get(URL + "/11.222.333/0001-81")).andExpect(status().isNotFound());
        verify(service, never()).consultarPorCnpj(any());
    }

    @Test
    void consultaComCnpjInvalidoDevolve400() throws Exception {
        when(service.consultarPorCnpj(any()))
                .thenThrow(new ParametroInvalidoException("cnpj", "cnpj com dígito verificador inválido"));

        mvc.perform(get(URL + "/11222333000182"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[?(@.campo == 'cnpj')].mensagem").value("cnpj com dígito verificador inválido"));
    }

    @Test
    void consultaComCnpjForaDaBaseDevolve404() throws Exception {
        when(service.consultarPorCnpj(any()))
                .thenThrow(new RecursoNaoEncontradoException("cnpj", "cnpj não encontrado na base"));

        mvc.perform(get(URL + "/11222333000181"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erros[?(@.campo == 'cnpj')].mensagem").value("cnpj não encontrado na base"));
    }

    // ---- RF05: exportação em CSV

    @Test
    void exportacaoDevolveOCsvComOsCabecalhosDeDownload() throws Exception {
        doAnswer(inv -> {
            ((java.io.OutputStream) inv.getArgument(1)).write("cnpj\r\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return null;
        }).when(service).exportarCsv(any(), any());

        mvc.perform(get(URL + "/exportacao"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"estabelecimentos.csv\""))
                .andExpect(content().string("cnpj\r\n"));
    }

    @Test
    void exportacaoUsaOsMesmosFiltrosDaBuscaESoAtivosPorPadrao() throws Exception {
        mvc.perform(get(URL + "/exportacao").param("uf", " sp ").param("cnaeFiscalPrincipal", "6201501"))
                .andExpect(status().isOk());

        var captor = ArgumentCaptor.forClass(EstabelecimentoFiltroRequest.class);
        verify(service).exportarCsv(captor.capture(), any());
        assertEquals("SP", captor.getValue().uf());
        assertEquals("6201501", captor.getValue().cnaeFiscalPrincipal());
        assertEquals(SituacaoCadastral.ATIVA, captor.getValue().situacaoCadastral());
    }

    @Test
    void exportacaoNaoEhConfundidaComAConsultaPorCnpj() throws Exception {
        mvc.perform(get(URL + "/exportacao")).andExpect(status().isOk());

        verify(service, never()).consultarPorCnpj(any());
        verify(service, never()).buscarEstabelecimentos(any(), any());
    }

    @Test
    void exportacaoAcimaDoLimiteDevolve422EmJsonSemGerarArquivo() throws Exception {
        doThrow(new LimiteExportacaoExcedidoException(50000)).when(service).verificarLimiteExportacao(any());

        mvc.perform(get(URL + "/exportacao").header("Accept", "text/csv"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.startsWith("application/problem+json")))
                .andExpect(jsonPath("$.codigo").value("LIMITE_EXPORTACAO_EXCEDIDO"))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("50000")));

        verify(service, never()).exportarCsv(any(), any());
    }

    @Test
    void exportacaoComFiltroInvalidoDevolve400EmJsonSemTocarNoBanco() throws Exception {
        mvc.perform(get(URL + "/exportacao").param("uf", "XX").header("Accept", "text/csv"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[?(@.campo == 'uf')].mensagem").value("uf inexistente"));

        verifyNoInteractions(service);
    }
}
