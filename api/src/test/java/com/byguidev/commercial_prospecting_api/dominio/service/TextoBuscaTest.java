package com.byguidev.commercial_prospecting_api.dominio.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TextoBuscaTest {
    @Test
    void removeAcentoECedilhaEPassaParaMaiusculas() {
        assertEquals("ACAO SAO JOSE", TextoBusca.normalizar("Ação São José"));
    }

    @Test
    void reduzEspacosRepetidosEApara() {
        assertEquals("TRANSPORTE DE CARGA", TextoBusca.normalizar("  transporte   de\tcarga "));
    }

    @Test
    void nuloViraVazio() {
        assertEquals("", TextoBusca.normalizar(null));
    }
}
