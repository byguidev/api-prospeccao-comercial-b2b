package com.byguidev.commercial_prospecting_api.dominio.service;

import com.byguidev.commercial_prospecting_api.compartilhado.exception.RecursoNaoEncontradoException;
import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoProperties;
import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoRequest;
import com.byguidev.commercial_prospecting_api.dominio.dto.CodigoDescricao;
import com.byguidev.commercial_prospecting_api.dominio.dto.DominioFiltroRequest;
import com.byguidev.commercial_prospecting_api.dominio.model.constant.TabelaDominio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Slice;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DominioServiceTest {
    private static final PaginacaoRequest PRIMEIRA = new PaginacaoRequest(null, null);

    @Mock
    CacheDominios cache;

    DominioService service;

    @BeforeEach
    void setUp() {
        service = new DominioService(cache, new PaginacaoProperties(20, 100));
    }

    private static List<String> codigos(Slice<CodigoDescricao> fatia) {
        return fatia.getContent().stream().map(CodigoDescricao::codigo).toList();
    }

    // n itens com códigos "0001".."n", já em ordem, como o cache os entrega
    private static List<ItemDominio> municipios(int n) {
        return IntStream.rangeClosed(1, n)
                .mapToObj(i -> ItemDominio.de(String.format("%04d", i), "MUNICIPIO " + i))
                .toList();
    }

    // aceite: tabela de cnae, busca "transporte" -> só os códigos cuja descrição contém o texto
    @Test
    void buscaTrazSoAsDescricoesQueContemOTexto() {
        when(cache.itens(TabelaDominio.CNAES)).thenReturn(List.of(
                ItemDominio.de("0111301", "Cultivo de arroz"),
                ItemDominio.de("4930201", "Transporte rodoviário de carga"),
                ItemDominio.de("5111100", "Transporte aéreo de passageiros regular")));

        var fatia = service.listar("cnaes", new DominioFiltroRequest("transporte"), PRIMEIRA);

        assertEquals(List.of("4930201", "5111100"), codigos(fatia));
    }

    @Test
    void buscaIgnoraAcentoEMaiusculasDosDoisLados() {
        when(cache.itens(TabelaDominio.MUNICIPIOS)).thenReturn(List.of(
                ItemDominio.de("7107", "SAO PAULO"), ItemDominio.de("6001", "RIO DE JANEIRO")));

        var fatia = service.listar("municipios", new DominioFiltroRequest("são paulo"), PRIMEIRA);

        assertEquals(List.of("7107"), codigos(fatia));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void buscaEmBrancoNaoFiltra(String busca) {
        when(cache.itens(TabelaDominio.MOTIVOS)).thenReturn(List.of(
                ItemDominio.de("00", "SEM MOTIVO"), ItemDominio.de("01", "EXTINCAO POR ENCERRAMENTO")));

        assertEquals(2, service.listar("motivos", new DominioFiltroRequest(busca), PRIMEIRA).getNumberOfElements());
    }

    @Test
    void itemSemDescricaoSaiSemBuscaMasNaoCasaComBusca() {
        when(cache.itens(TabelaDominio.PAISES)).thenReturn(List.of(ItemDominio.de("999", null)));

        assertEquals(1, service.listar("paises", new DominioFiltroRequest(null), PRIMEIRA).getNumberOfElements());
        assertTrue(service.listar("paises", new DominioFiltroRequest("a"), PRIMEIRA).isEmpty());
    }

    // aceite: tamanho de página acima do máximo é limitado ao máximo (RNF02)
    @Test
    void tamanhoAcimaDoMaximoEhLimitado() {
        when(cache.itens(TabelaDominio.MUNICIPIOS)).thenReturn(municipios(150));

        var fatia = service.listar("municipios", new DominioFiltroRequest(null), new PaginacaoRequest(0, 500));

        assertEquals(100, fatia.getSize());
        assertEquals(100, fatia.getNumberOfElements());
        assertTrue(fatia.hasNext());
    }

    @Test
    void semTamanhoUsaOPadrao() {
        when(cache.itens(TabelaDominio.MUNICIPIOS)).thenReturn(municipios(150));

        var fatia = service.listar("municipios", new DominioFiltroRequest(null), PRIMEIRA);

        assertEquals(20, fatia.getSize());
        assertEquals(20, fatia.getNumberOfElements());
    }

    @Test
    void ultimaPaginaNaoTemProxima() {
        when(cache.itens(TabelaDominio.MUNICIPIOS)).thenReturn(municipios(150));

        var fatia = service.listar("municipios", new DominioFiltroRequest(null), new PaginacaoRequest(1, 100));

        assertEquals(50, fatia.getNumberOfElements());
        assertEquals("0101", fatia.getContent().getFirst().codigo());
        assertFalse(fatia.hasNext());
    }

    @Test
    void paginaAlemDoFimVemVaziaSemErro() {
        when(cache.itens(TabelaDominio.MUNICIPIOS)).thenReturn(municipios(150));

        var fatia = service.listar("municipios", new DominioFiltroRequest(null), new PaginacaoRequest(Integer.MAX_VALUE, 100));

        assertTrue(fatia.isEmpty());
        assertFalse(fatia.hasNext());
    }

    @Test
    void tabelaInexistenteNaoConsultaOCache() {
        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.listar("empresas", new DominioFiltroRequest(null), PRIMEIRA));

        verifyNoInteractions(cache);
    }
}
