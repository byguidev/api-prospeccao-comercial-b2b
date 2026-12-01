package com.byguidev.commercial_prospecting_api.estabelecimento.model.embedded;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EstabelecimentoIdTest {

    @Test
    void toStringAplicaAMascaraDoCnpj() {
        assertEquals("12.345.678/0001-95", new EstabelecimentoId("12345678", "0001", "95").toString());
    }

    @Test
    void idIncompletoNaoQuebraOToString() {
        assertEquals("null/null-null", new EstabelecimentoId().toString());
    }
}
