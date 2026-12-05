package com.byguidev.commercial_prospecting_api.estabelecimento.service;

import com.byguidev.commercial_prospecting_api.compartilhado.exception.LimiteExportacaoExcedidoException;
import com.byguidev.commercial_prospecting_api.compartilhado.exception.ParametroInvalidoException;
import com.byguidev.commercial_prospecting_api.compartilhado.exception.RecursoNaoEncontradoException;
import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoProperties;
import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoRequest;
import com.byguidev.commercial_prospecting_api.dominio.dto.CodigoDescricao;
import com.byguidev.commercial_prospecting_api.dominio.model.Cnae;
import com.byguidev.commercial_prospecting_api.dominio.model.Motivo;
import com.byguidev.commercial_prospecting_api.dominio.model.Municipio;
import com.byguidev.commercial_prospecting_api.dominio.model.Pais;
import com.byguidev.commercial_prospecting_api.dominio.model.constant.TabelaDominio;
import com.byguidev.commercial_prospecting_api.dominio.repository.CnaeRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.MotivoRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.MunicipioRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.PaisRepository;
import com.byguidev.commercial_prospecting_api.dominio.service.CacheDominios;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoFiltroRequest;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoResponseDTO;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.Estabelecimento;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.constant.SituacaoCadastral;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.embedded.Endereco;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.embedded.EstabelecimentoId;
import com.byguidev.commercial_prospecting_api.estabelecimento.repository.EstabelecimentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor.SpecificationFluentQuery;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EstabelecimentoServiceTest {
    @Mock
    EstabelecimentoRepository repository;

    @Mock
    CnaeRepository cnaeRepository;

    @Mock
    MotivoRepository motivoRepository;

    @Mock
    MunicipioRepository municipioRepository;

    @Mock
    PaisRepository paisRepository;

    @Mock
    CacheDominios cacheDominios;

    @Mock
    SpecificationFluentQuery<Estabelecimento> consulta;

    EstabelecimentoService service;

    @BeforeEach
    @SuppressWarnings({"unchecked", "rawtypes"})
    void setUp() {
        service = new EstabelecimentoService(repository, cnaeRepository, motivoRepository, municipioRepository,
                paisRepository, new PaginacaoProperties(20, 100), new ExportacaoProperties(3), cacheDominios);
        // o repositório entrega a consulta fluente ao lambda do service, que pede a fatia.
        // lenient: os testes da consulta por cnpj não passam pelo findBy
        lenient().when(repository.findBy(any(Specification.class), any(Function.class)))
                .thenAnswer(inv -> ((Function) inv.getArgument(1)).apply(consulta));
        // lenient: alguns testes trocam a fatia devolvida
        lenient().when(consulta.slice(any(Pageable.class))).thenReturn(new SliceImpl<>(List.of()));
    }

    private static EstabelecimentoFiltroRequest semFiltros() {
        return new EstabelecimentoFiltroRequest(null, null, null, null, null, null, null, null, null, null, null, null, null, null);
    }

    // chama o service e devolve o Pageable que chegou à consulta
    private Pageable pageableUsado(PaginacaoRequest paginacao) {
        service.buscarEstabelecimentos(semFiltros(), paginacao);
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(consulta).slice(captor.capture());
        return captor.getValue();
    }

    @Test
    void semParametrosUsaPaginaZeroETamanhoPadrao() {
        Pageable p = pageableUsado(new PaginacaoRequest(null, null));
        assertEquals(0, p.getPageNumber());
        assertEquals(20, p.getPageSize());
    }

    @Test
    void tamanhoAcimaDoMaximoELimitado() {
        assertEquals(100, pageableUsado(new PaginacaoRequest(0, 500)).getPageSize());
    }

    @Test
    void tamanhoEPaginaInformadosSaoRespeitados() {
        Pageable p = pageableUsado(new PaginacaoRequest(3, 50));
        assertEquals(3, p.getPageNumber());
        assertEquals(50, p.getPageSize());
    }

    @Test
    void ordemEhSempreOCnpj() {
        Sort sort = pageableUsado(new PaginacaoRequest(2, 10)).getSort();
        assertEquals(List.of("id.cnpjBasico", "id.cnpjOrdem", "id.cnpjDv"),
                sort.stream().map(Sort.Order::getProperty).toList());
    }

    @Test
    void converteCadaEstabelecimentoEmDTO() {
        var estabelecimento = new Estabelecimento();
        estabelecimento.setId(new EstabelecimentoId("12345678", "0001", "95"));
        estabelecimento.setSituacaoCadastral(SituacaoCadastral.ATIVA);
        when(consulta.slice(any(Pageable.class)))
                .thenReturn(new SliceImpl<>(List.of(estabelecimento), PageRequest.of(0, 20), true));

        var fatia = service.buscarEstabelecimentos(semFiltros(), new PaginacaoRequest(null, null));

        assertEquals(1, fatia.getContent().size());
        assertEquals("12345678", fatia.getContent().getFirst().cnpjBasico());
        assertEquals("0001", fatia.getContent().getFirst().cnpjOrdem());
        assertEquals("95", fatia.getContent().getFirst().cnpjDv());
        assertEquals(new CodigoDescricao("02", "Ativa"), fatia.getContent().getFirst().situacaoCadastral());
        assertEquals(0, fatia.getNumber());
        assertTrue(fatia.hasNext());
    }

    private static Estabelecimento estabelecimentoEm(String municipio) {
        var endereco = new Endereco();
        endereco.setMunicipio(municipio);
        var e = new Estabelecimento();
        e.setId(new EstabelecimentoId("12345678", "0001", "95"));
        e.setEndereco(endereco);
        return e;
    }

    private static Estabelecimento estabelecimentoComCodigos(String cnaePrincipal, String cnaesSecundarios, String motivo,
                                                             String municipio, String pais) {
        var e = estabelecimentoEm(municipio);
        e.getEndereco().setPais(pais);
        e.setCnaeFiscalPrincipal(cnaePrincipal);
        e.setCnaeFiscalSecundaria(cnaesSecundarios);
        e.setMotivoSituacaoCadastral(motivo);
        return e;
    }

    private static Municipio municipio(String codigo, String descricao) {
        var m = new Municipio();
        m.setCodigo(codigo);
        m.setDescricao(descricao);
        return m;
    }

    private static Cnae cnae(String codigo, String descricao) {
        var c = new Cnae();
        c.setCodigo(codigo);
        c.setDescricao(descricao);
        return c;
    }

    private static Motivo motivo(String codigo, String descricao) {
        var m = new Motivo();
        m.setCodigo(codigo);
        m.setDescricao(descricao);
        return m;
    }

    private static Pais pais(String codigo, String descricao) {
        var p = new Pais();
        p.setCodigo(codigo);
        p.setDescricao(descricao);
        return p;
    }

    private Slice<EstabelecimentoResponseDTO> buscarComResultado(Estabelecimento... estabelecimentos) {
        when(consulta.slice(any(Pageable.class))).thenReturn(new SliceImpl<>(List.of(estabelecimentos)));
        return service.buscarEstabelecimentos(semFiltros(), new PaginacaoRequest(null, null));
    }

    // um findAllById por tabela, com os códigos da página sem repetição, em vez de uma consulta por estabelecimento
    @Test
    void buscaAsDescricoesDeCadaTabelaEmUmaConsultaSo() {
        when(cnaeRepository.findAllById(List.of("6201501", "6202300", "4711302")))
                .thenReturn(List.of(cnae("6201501", "DESENVOLVIMENTO"), cnae("6202300", "CUSTOMIZAVEL"), cnae("4711302", "SUPERMERCADOS")));
        when(motivoRepository.findAllById(List.of("00"))).thenReturn(List.of(motivo("00", "SEM MOTIVO")));
        when(municipioRepository.findAllById(List.of("7107", "6291")))
                .thenReturn(List.of(municipio("7107", "SAO PAULO"), municipio("6291", "CAMPINAS")));
        when(paisRepository.findAllById(List.of("105"))).thenReturn(List.of(pais("105", "BRASIL")));

        var fatia = buscarComResultado(
                estabelecimentoComCodigos("6201501", "6202300", "00", "7107", "105"),
                estabelecimentoComCodigos("4711302", "6201501,6202300", "00", "6291", "105"));

        var primeiro = fatia.getContent().get(0);
        var segundo = fatia.getContent().get(1);
        assertEquals(new CodigoDescricao("6201501", "DESENVOLVIMENTO"), primeiro.cnaeFiscalPrincipal());
        assertEquals(new CodigoDescricao("4711302", "SUPERMERCADOS"), segundo.cnaeFiscalPrincipal());
        assertEquals(List.of(new CodigoDescricao("6201501", "DESENVOLVIMENTO"), new CodigoDescricao("6202300", "CUSTOMIZAVEL")),
                segundo.cnaeFiscalSecundaria());
        assertEquals(new CodigoDescricao("00", "SEM MOTIVO"), primeiro.motivoSituacaoCadastral());
        assertEquals(new CodigoDescricao("7107", "SAO PAULO"), primeiro.endereco().municipio());
        assertEquals(new CodigoDescricao("6291", "CAMPINAS"), segundo.endereco().municipio());
        assertEquals(new CodigoDescricao("105", "BRASIL"), segundo.endereco().pais());
    }

    @Test
    void codigoForaDaTabelaMantemOCodigoComDescricaoNula() {
        when(municipioRepository.findAllById(List.of("9999"))).thenReturn(List.of());

        var endereco = buscarComResultado(estabelecimentoEm("9999")).getContent().getFirst().endereco();

        assertEquals(new CodigoDescricao("9999", null), endereco.municipio());
    }

    @Test
    void codigoSemDescricaoNaTabelaFicaComDescricaoNula() {
        when(municipioRepository.findAllById(List.of("7107"))).thenReturn(List.of(municipio("7107", null)));

        var endereco = buscarComResultado(estabelecimentoEm("7107")).getContent().getFirst().endereco();

        assertEquals(new CodigoDescricao("7107", null), endereco.municipio());
    }

    @Test
    void estabelecimentoSemMunicipioConviveComOsDemaisDaPagina() {
        when(municipioRepository.findAllById(List.of("7107"))).thenReturn(List.of(municipio("7107", "SAO PAULO")));

        var fatia = buscarComResultado(estabelecimentoEm(null), estabelecimentoEm("7107"));

        assertNull(fatia.getContent().get(0).endereco().municipio());
        assertEquals(new CodigoDescricao("7107", "SAO PAULO"), fatia.getContent().get(1).endereco().municipio());
    }

    @Test
    void semCodigosNaPaginaNaoConsultaAsTabelas() {
        var semEndereco = estabelecimentoEm(null);
        semEndereco.setEndereco(null);

        buscarComResultado(estabelecimentoEm(null), semEndereco);

        verifyNoInteractions(cnaeRepository, motivoRepository, municipioRepository, paisRepository);
    }

    @Test
    void consultaPorCnpjInvalidoParaAntesDoBanco() {
        assertThrows(ParametroInvalidoException.class, () -> service.consultarPorCnpj("11222333000182"));

        verify(repository, never()).findById(any());
        verifyNoInteractions(cnaeRepository, motivoRepository, municipioRepository, paisRepository);
    }

    @Test
    void consultaPorCnpjForaDaBaseDevolveNaoEncontrado() {
        when(repository.findById(new EstabelecimentoId("11222333", "0001", "81"))).thenReturn(Optional.empty());

        var e = assertThrows(RecursoNaoEncontradoException.class, () -> service.consultarPorCnpj("11222333000181"));

        assertEquals("cnpj", e.getCampo());
    }

    // a filial é procurada pela própria chave, não pela da matriz (RN02.5)
    @Test
    void consultaPorCnpjUsaAChaveCompleta() {
        when(repository.findById(any())).thenReturn(Optional.of(estabelecimentoEm(null)));

        service.consultarPorCnpj("11222333000262");

        verify(repository).findById(new EstabelecimentoId("11222333", "0002", "62"));
    }

    @Test
    void consultaPorCnpjDevolveCodigosComDescricao() {
        var estabelecimento = estabelecimentoComCodigos("6201501", "6202300", "00", "7107", "105");
        when(repository.findById(any())).thenReturn(Optional.of(estabelecimento));
        when(cnaeRepository.findAllById(List.of("6201501", "6202300")))
                .thenReturn(List.of(cnae("6201501", "DESENVOLVIMENTO"), cnae("6202300", "CUSTOMIZAVEL")));
        when(municipioRepository.findAllById(List.of("7107"))).thenReturn(List.of(municipio("7107", "SAO PAULO")));

        var dto = service.consultarPorCnpj("11222333000181");

        assertEquals(new CodigoDescricao("6201501", "DESENVOLVIMENTO"), dto.cnaeFiscalPrincipal());
        assertEquals(new CodigoDescricao("7107", "SAO PAULO"), dto.endereco().municipio());
    }

    // ---- RF05: exportação em CSV

    @Test
    void exportacaoDentroDoLimiteNaoLanca() {
        when(repository.excedeLimite(any(), eq(3))).thenReturn(false);

        service.verificarLimiteExportacao(semFiltros());

        verify(repository).excedeLimite(any(), eq(3));
    }

    @Test
    void exportacaoAcimaDoLimiteLancaComOLimiteConfigurado() {
        when(repository.excedeLimite(any(), eq(3))).thenReturn(true);

        var erro = assertThrows(LimiteExportacaoExcedidoException.class, () -> service.verificarLimiteExportacao(semFiltros()));

        assertEquals(3, erro.getLimite());
        assertTrue(erro.getMessage().contains("3"));
    }

    @SuppressWarnings("unchecked")
    private void repositorioEntrega(Estabelecimento... estabelecimentos) {
        doAnswer(inv -> {
            ((java.util.function.Consumer<List<Estabelecimento>>) inv.getArgument(3)).accept(List.of(estabelecimentos));
            return null;
        }).when(repository).paraCadaLote(any(), any(), anyInt(), any());
    }

    private String exportar() throws Exception {
        var saida = new ByteArrayOutputStream();
        service.exportarCsv(semFiltros(), saida);
        return saida.toString(StandardCharsets.UTF_8);
    }

    @Test
    void csvComecaComBomECabecalhoEUmaLinhaPorEstabelecimento() throws Exception {
        var segundo = estabelecimentoEm("7107");
        segundo.setId(new EstabelecimentoId("12345678", "0002", "76"));
        repositorioEntrega(estabelecimentoEm("7107"), segundo);

        String csv = exportar();

        assertTrue(csv.startsWith("\uFEFFcnpj;cnpj_basico;"));
        String[] linhas = csv.split("\r\n");
        assertEquals(3, linhas.length);
        assertTrue(linhas[1].startsWith("12345678000195;12345678;"));
        assertTrue(linhas[2].startsWith("12345678000276;12345678;"));
    }

    @Test
    void csvUsaAsDescricoesDoCacheDeDominios() throws Exception {
        when(cacheDominios.descricoes(TabelaDominio.MUNICIPIOS)).thenReturn(Map.of("7107", "SAO PAULO"));
        when(cacheDominios.descricoes(TabelaDominio.CNAES)).thenReturn(Map.of("6201501", "DESENVOLVIMENTO"));
        when(cacheDominios.descricoes(TabelaDominio.MOTIVOS)).thenReturn(Map.of());
        when(cacheDominios.descricoes(TabelaDominio.PAISES)).thenReturn(Map.of());
        repositorioEntrega(estabelecimentoComCodigos("6201501", "6202300", null, "7107", null));

        String linha = exportar().split("\r\n")[1];

        assertTrue(linha.contains(";6201501;DESENVOLVIMENTO;6202300;"));
        assertTrue(linha.contains(";7107;SAO PAULO;"));
        verifyNoInteractions(cnaeRepository, motivoRepository, municipioRepository, paisRepository);
    }

    @Test
    void semResultadoOCsvTemSoOCabecalho() throws Exception {
        repositorioEntrega();

        String[] linhas = exportar().split("\r\n");

        assertEquals(1, linhas.length);
    }

    @Test
    void csvUsaAMesmaOrdemDaBuscaELotes() throws Exception {
        repositorioEntrega();

        exportar();

        ArgumentCaptor<Sort> ordem = ArgumentCaptor.forClass(Sort.class);
        verify(repository).paraCadaLote(any(), ordem.capture(), eq(1000), any());
        assertEquals(List.of("id.cnpjBasico", "id.cnpjOrdem", "id.cnpjDv"),
                ordem.getValue().stream().map(Sort.Order::getProperty).toList());
    }
}
