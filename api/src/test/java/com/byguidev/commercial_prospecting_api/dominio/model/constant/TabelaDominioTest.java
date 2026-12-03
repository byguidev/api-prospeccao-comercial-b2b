package com.byguidev.commercial_prospecting_api.dominio.model.constant;

import com.byguidev.commercial_prospecting_api.compartilhado.exception.RecursoNaoEncontradoException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TabelaDominioTest {
    @ParameterizedTest
    @EnumSource(TabelaDominio.class)
    void cadaTabelaEhEncontradaPeloProprioCaminho(TabelaDominio tabela) {
        assertEquals(tabela, TabelaDominio.doCaminho(tabela.getCaminho()));
    }

    @Test
    void caminhoIgnoraMaiusculasEEspacos() {
        assertEquals(TabelaDominio.CNAES, TabelaDominio.doCaminho(" CNAES "));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"cnae", "empresas", "cnaes;drop"})
    void tabelaForaDaListaEhNaoEncontradaEListaAsValidas(String caminho) {
        var erro = assertThrows(RecursoNaoEncontradoException.class, () -> TabelaDominio.doCaminho(caminho));

        assertEquals("tabela", erro.getCampo());
        assertTrue(erro.getMessage().contains("cnaes, municipios, naturezas, qualificacoes, paises, motivos"));
    }
}
