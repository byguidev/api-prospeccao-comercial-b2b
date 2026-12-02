package com.byguidev.commercial_prospecting_api.compartilhado.cnpj;

import com.byguidev.commercial_prospecting_api.compartilhado.exception.ParametroInvalidoException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CnpjBasicoTest {

    @Test
    void aceitaOitoDigitos() {
        assertEquals("11222333", CnpjBasico.de("11222333").valor());
    }

    @Test
    void aceitaLetrasEConverteMinusculaEmMaiuscula() {
        assertEquals("12ABC345", CnpjBasico.de("12abc345").valor());
    }

    // 00.000.000/0001-91 é o banco do brasil: caracteres repetidos não tornam o cnpj básico inválido
    @Test
    void aceitaZerosRepetidos() {
        assertEquals("00000000", CnpjBasico.de("00000000").valor());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "1122233", "112223334", "11.222.333", "1122 2333", "11222333000181"})
    void recusaFormatoInvalido(String informado) {
        var e = assertThrows(ParametroInvalidoException.class, () -> CnpjBasico.de(informado));

        assertEquals("cnpjBasico", e.getCampo());
        assertEquals("cnpj básico deve ter 8 caracteres, sem máscara", e.getMessage());
    }
}
