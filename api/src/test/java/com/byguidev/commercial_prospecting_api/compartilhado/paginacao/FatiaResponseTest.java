package com.byguidev.commercial_prospecting_api.compartilhado.paginacao;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FatiaResponseTest {

    @Test
    void deCopiaConteudoPaginaTamanhoETemProxima() {
        var fatia = FatiaResponse.de(new SliceImpl<>(List.of("a", "b"), PageRequest.of(2, 10), true));

        assertEquals(List.of("a", "b"), fatia.conteudo());
        assertEquals(2, fatia.pagina());
        assertEquals(10, fatia.tamanho());
        assertTrue(fatia.temProxima());
    }

    @Test
    void ultimaFatiaTemProximaFalse() {
        var fatia = FatiaResponse.de(new SliceImpl<>(List.of("a"), PageRequest.of(0, 10), false));

        assertFalse(fatia.temProxima());
    }
}
