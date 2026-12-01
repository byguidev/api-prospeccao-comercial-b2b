package com.byguidev.commercial_prospecting_api.estabelecimento.service;

import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoProperties;
import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoRequest;
import com.byguidev.commercial_prospecting_api.dominio.model.Municipio;
import com.byguidev.commercial_prospecting_api.dominio.repository.MunicipioRepository;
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
    MunicipioRepository municipioRepository;

    @Mock
    SpecificationFluentQuery<Estabelecimento> consulta;

    EstabelecimentoService service;

    @BeforeEach
    @SuppressWarnings({"unchecked", "rawtypes"})
    void setUp() {
        service = new EstabelecimentoService(repository, municipioRepository, new PaginacaoProperties(20, 100));
        // o repositório entrega a consulta fluente ao lambda do service, que pede a fatia
        when(repository.findBy(any(Specification.class), any(Function.class)))
                .thenAnswer(inv -> ((Function) inv.getArgument(1)).apply(consulta));
        // a consulta pede empresa e simples junto e devolve ela mesma, para seguir encadeando
        lenient().when(consulta.project(anyCollection())).thenReturn(consulta);
        // lenient: alguns testes trocam a fatia devolvida
        lenient().when(consulta.slice(any(Pageable.class))).thenReturn(new SliceImpl<>(List.of()));
    }

    // chama o service e devolve o Pageable que chegou à consulta
    private Pageable pageableUsado(PaginacaoRequest paginacao) {
        var filtros = new EstabelecimentoFiltroRequest(null, null, null, null, null, null, null, null, null, null, null, null, null, null);
        service.buscarEstabelecimentos(filtros, paginacao);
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
        var filtros = new EstabelecimentoFiltroRequest(null, null, null, null, null, null, null, null, null, null, null, null, null, null);

        var fatia = service.buscarEstabelecimentos(filtros, new PaginacaoRequest(null, null));

        assertEquals(1, fatia.getContent().size());
        assertEquals("12.345.678/0001-95", fatia.getContent().getFirst().cnpj());
        assertEquals("02", fatia.getContent().getFirst().situacaoCadastral());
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

    private static Municipio municipio(String codigo, String descricao) {
        var m = new Municipio();
        m.setCodigo(codigo);
        m.setDescricao(descricao);
        return m;
    }

    private Slice<EstabelecimentoResponseDTO> buscarComResultado(Estabelecimento... estabelecimentos) {
        when(consulta.slice(any(Pageable.class))).thenReturn(new SliceImpl<>(List.of(estabelecimentos)));
        var filtros = new EstabelecimentoFiltroRequest(null, null, null, null, null, null, null, null, null, null, null, null, null, null);
        return service.buscarEstabelecimentos(filtros, new PaginacaoRequest(null, null));
    }

    // um findAllById só, com os códigos sem repetição, em vez de uma consulta por estabelecimento
    @Test
    void buscaOsNomesDosMunicipiosDaPaginaEmUmaConsultaSo() {
        when(municipioRepository.findAllById(List.of("7107", "3550")))
                .thenReturn(List.of(municipio("7107", "SAO PAULO"), municipio("3550", "CAMPINAS")));

        var fatia = buscarComResultado(estabelecimentoEm("7107"), estabelecimentoEm("3550"), estabelecimentoEm("7107"));

        assertEquals(List.of("SAO PAULO", "CAMPINAS", "SAO PAULO"),
                fatia.getContent().stream().map(d -> d.endereco().nomeMunicipio()).toList());
        assertEquals(List.of("7107", "3550", "7107"),
                fatia.getContent().stream().map(d -> d.endereco().codigoMunicipio()).toList());
        verify(municipioRepository).findAllById(List.of("7107", "3550"));
    }

    @Test
    void municipioForaDaTabelaFicaSemNomeMasMantemOCodigo() {
        when(municipioRepository.findAllById(List.of("9999"))).thenReturn(List.of());

        var endereco = buscarComResultado(estabelecimentoEm("9999")).getContent().getFirst().endereco();

        assertEquals("9999", endereco.codigoMunicipio());
        assertNull(endereco.nomeMunicipio());
    }

    @Test
    void municipioSemDescricaoNaTabelaFicaSemNome() {
        when(municipioRepository.findAllById(List.of("7107"))).thenReturn(List.of(municipio("7107", null)));

        var endereco = buscarComResultado(estabelecimentoEm("7107")).getContent().getFirst().endereco();

        assertEquals("7107", endereco.codigoMunicipio());
        assertNull(endereco.nomeMunicipio());
    }

    @Test
    void estabelecimentoSemMunicipioConvivecomOsDemaisDaPagina() {
        when(municipioRepository.findAllById(List.of("7107"))).thenReturn(List.of(municipio("7107", "SAO PAULO")));

        var fatia = buscarComResultado(estabelecimentoEm(null), estabelecimentoEm("7107"));

        assertNull(fatia.getContent().get(0).endereco().nomeMunicipio());
        assertEquals("SAO PAULO", fatia.getContent().get(1).endereco().nomeMunicipio());
    }

    @Test
    void semMunicipioNaPaginaNaoConsultaATabela() {
        var semEndereco = estabelecimentoEm(null);
        semEndereco.setEndereco(null);

        buscarComResultado(estabelecimentoEm(null), semEndereco);

        verifyNoInteractions(municipioRepository);
    }
}
