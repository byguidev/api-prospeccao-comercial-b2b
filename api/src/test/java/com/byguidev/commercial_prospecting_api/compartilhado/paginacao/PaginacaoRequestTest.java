package com.byguidev.commercial_prospecting_api.compartilhado.paginacao;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PaginacaoRequestTest {
    private static final PaginacaoProperties LIMITES = new PaginacaoProperties(20, 100);

    @Test
    void semPaginaETamanhoUsaPrimeiraPaginaEOTamanhoPadrao() {
        Pageable pageable = new PaginacaoRequest(null, null).paraPageable(LIMITES, Sort.unsorted());

        assertEquals(0, pageable.getPageNumber());
        assertEquals(20, pageable.getPageSize());
    }

    @Test
    void tamanhoInformadoDentroDoMaximoEhMantido() {
        Pageable pageable = new PaginacaoRequest(3, 50).paraPageable(LIMITES, Sort.unsorted());

        assertEquals(3, pageable.getPageNumber());
        assertEquals(50, pageable.getPageSize());
    }

    @Test
    void tamanhoAcimaDoMaximoEhLimitado() {
        assertEquals(100, new PaginacaoRequest(0, 500).paraPageable(LIMITES, Sort.unsorted()).getPageSize());
    }

    @Test
    void repassaAOrdem() {
        Sort ordem = Sort.by("id.cnpjBasico");

        assertEquals(ordem, new PaginacaoRequest(null, null).paraPageable(LIMITES, ordem).getSort());
    }
}
