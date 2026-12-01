package com.byguidev.commercial_prospecting_api.estabelecimento.service;

import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoProperties;
import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoRequest;
import com.byguidev.commercial_prospecting_api.dominio.dto.CodigoDescricao;
import com.byguidev.commercial_prospecting_api.dominio.model.Cnae;
import com.byguidev.commercial_prospecting_api.dominio.model.Motivo;
import com.byguidev.commercial_prospecting_api.dominio.model.Municipio;
import com.byguidev.commercial_prospecting_api.dominio.model.Natureza;
import com.byguidev.commercial_prospecting_api.dominio.model.Pais;
import com.byguidev.commercial_prospecting_api.dominio.model.Qualificacao;
import com.byguidev.commercial_prospecting_api.dominio.repository.CnaeRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.MotivoRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.MunicipioRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.NaturezaRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.PaisRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.QualificacaoRepository;
import com.byguidev.commercial_prospecting_api.empresa.model.Empresa;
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

import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.lenient;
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
    NaturezaRepository naturezaRepository;

    @Mock
    PaisRepository paisRepository;

    @Mock
    QualificacaoRepository qualificacaoRepository;

    @Mock
    SpecificationFluentQuery<Estabelecimento> consulta;

    EstabelecimentoService service;

    @BeforeEach
    @SuppressWarnings({"unchecked", "rawtypes"})
    void setUp() {
        service = new EstabelecimentoService(repository, cnaeRepository, motivoRepository, municipioRepository,
                naturezaRepository, paisRepository, qualificacaoRepository, new PaginacaoProperties(20, 100));
        // o repositório entrega a consulta fluente ao lambda do service, que pede a fatia
        when(repository.findBy(any(Specification.class), any(Function.class)))
                .thenAnswer(inv -> ((Function) inv.getArgument(1)).apply(consulta));
        // a consulta pede empresa e simples junto e devolve ela mesma, para seguir encadeando
        lenient().when(consulta.project(anyCollection())).thenReturn(consulta);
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
        assertEquals("12.345.678/0001-95", fatia.getContent().getFirst().cnpj());
        assertEquals(new CodigoDescricao("02", "Ativa"), fatia.getContent().getFirst().situacaoCadastral());
        assertEquals(0, fatia.getNumber());
        assertTrue(fatia.hasNext());
    }

    @Test
    void carregaEmpresaESimplesNaMesmaConsulta() {
        pageableUsado(new PaginacaoRequest(null, null));

        verify(consulta).project(List.of("empresa", "empresa.simples"));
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
                                                             String municipio, String pais, String natureza, String qualificacao) {
        var e = estabelecimentoEm(municipio);
        e.getEndereco().setPais(pais);
        e.setCnaeFiscalPrincipal(cnaePrincipal);
        e.setCnaeFiscalSecundaria(cnaesSecundarios);
        e.setMotivoSituacaoCadastral(motivo);
        var empresa = new Empresa();
        empresa.setNaturezaJuridica(natureza);
        empresa.setQualificacaoResponsavel(qualificacao);
        e.setEmpresa(empresa);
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

    private static Natureza natureza(String codigo, String descricao) {
        var n = new Natureza();
        n.setCodigo(codigo);
        n.setDescricao(descricao);
        return n;
    }

    private static Pais pais(String codigo, String descricao) {
        var p = new Pais();
        p.setCodigo(codigo);
        p.setDescricao(descricao);
        return p;
    }

    private static Qualificacao qualificacao(String codigo, String descricao) {
        var q = new Qualificacao();
        q.setCodigo(codigo);
        q.setDescricao(descricao);
        return q;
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
        when(naturezaRepository.findAllById(List.of("2062"))).thenReturn(List.of(natureza("2062", "LIMITADA")));
        when(paisRepository.findAllById(List.of("105"))).thenReturn(List.of(pais("105", "BRASIL")));
        when(qualificacaoRepository.findAllById(List.of("49", "05")))
                .thenReturn(List.of(qualificacao("49", "SOCIO-ADMINISTRADOR"), qualificacao("05", "ADMINISTRADOR")));

        var fatia = buscarComResultado(
                estabelecimentoComCodigos("6201501", "6202300", "00", "7107", "105", "2062", "49"),
                estabelecimentoComCodigos("4711302", "6201501,6202300", "00", "6291", "105", "2062", "05"));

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
        assertEquals(new CodigoDescricao("2062", "LIMITADA"), primeiro.empresa().naturezaJuridica());
        assertEquals(new CodigoDescricao("05", "ADMINISTRADOR"), segundo.empresa().qualificacaoResponsavel());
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

        verifyNoInteractions(cnaeRepository, motivoRepository, municipioRepository,
                naturezaRepository, paisRepository, qualificacaoRepository);
    }
}
