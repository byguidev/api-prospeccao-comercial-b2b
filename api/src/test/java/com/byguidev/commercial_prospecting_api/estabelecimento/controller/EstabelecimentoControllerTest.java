package com.byguidev.commercial_prospecting_api.estabelecimento.controller;

import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoRequest;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoFiltroRequest;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoResponseDTO;
import com.byguidev.commercial_prospecting_api.estabelecimento.service.EstabelecimentoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.http.HttpStatus;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EstabelecimentoControllerTest {
    @Mock
    EstabelecimentoService service;

    @InjectMocks
    EstabelecimentoController controller;

    private final EstabelecimentoFiltroRequest filtros =
            new EstabelecimentoFiltroRequest(null, null, null, "SP", null, null, null, null, null, null, null, null, null, null);
    private final PaginacaoRequest paginacao = new PaginacaoRequest(1, 5);

    @Test
    void repassaFiltrosEPaginacaoAoService() {
        when(service.buscarEstabelecimentos(filtros, paginacao)).thenReturn(new SliceImpl<>(List.of()));

        controller.buscarEstabelecimentos(filtros, paginacao);

        verify(service).buscarEstabelecimentos(filtros, paginacao);
    }

    @Test
    void respondeOkComFatiaMontadaDoSlice() {
        var item = mock(EstabelecimentoResponseDTO.class);
        when(service.buscarEstabelecimentos(filtros, paginacao))
                .thenReturn(new SliceImpl<>(List.of(item), PageRequest.of(1, 5), true));

        var resposta = controller.buscarEstabelecimentos(filtros, paginacao);

        assertEquals(HttpStatus.OK, resposta.getStatusCode());
        var fatia = resposta.getBody();
        assertEquals(List.of(item), fatia.conteudo());
        assertEquals(1, fatia.pagina());
        assertEquals(5, fatia.tamanho());
        assertTrue(fatia.temProxima());
    }

    @Test
    void consultaPorCnpjRespondeOkComODtoDoService() {
        var dto = mock(EstabelecimentoResponseDTO.class);
        when(service.consultarPorCnpj("11222333000181")).thenReturn(dto);

        var resposta = controller.consultarPorCnpj("11222333000181");

        assertEquals(HttpStatus.OK, resposta.getStatusCode());
        assertSame(dto, resposta.getBody());
    }
}
