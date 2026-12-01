package com.byguidev.commercial_prospecting_api.estabelecimento.service;

import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoProperties;
import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoRequest;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoFiltroRequest;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.Estabelecimento;
import com.byguidev.commercial_prospecting_api.estabelecimento.repository.EstabelecimentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor.SpecificationFluentQuery;

import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EstabelecimentoServiceTest {
    @Mock
    EstabelecimentoRepository repository;

    @Mock
    SpecificationFluentQuery<Estabelecimento> consulta;

    EstabelecimentoService service;

    @BeforeEach
    @SuppressWarnings({"unchecked", "rawtypes"})
    void setUp() {
        service = new EstabelecimentoService(repository, new PaginacaoProperties(20, 100));
        // o repositório entrega a consulta fluente ao lambda do service, que pede a fatia
        when(repository.findBy(any(Specification.class), any(Function.class)))
                .thenAnswer(inv -> ((Function) inv.getArgument(1)).apply(consulta));
        when(consulta.slice(any(Pageable.class))).thenReturn(new SliceImpl<>(List.of()));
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
}
