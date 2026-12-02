package com.byguidev.commercial_prospecting_api.compartilhado.cnpj;

import com.byguidev.commercial_prospecting_api.compartilhado.exception.ParametroInvalidoException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CnpjTest {
    private static final String FORMATO_INVALIDO = "cnpj deve ter 14 caracteres, sem máscara";

    @Test
    void aceitaSemMascara() {
        assertEquals(new Cnpj("11222333", "0001", "81"), Cnpj.de("11222333000181"));
    }

    // exemplo oficial da receita para o formato alfanumérico; minúscula vale como maiúscula
    @ParameterizedTest
    @ValueSource(strings = {"12ABC34501DE35", "12abc34501de35"})
    void aceitaAlfanumerico(String informado) {
        assertEquals(new Cnpj("12ABC345", "01DE", "35"), Cnpj.de(informado));
    }

    // o cnpj vem no caminho da url, então a máscara não é retirada: é recusada (RN02.1)
    @ParameterizedTest
    @ValueSource(strings = {"11.222.333/0001-81", "11.222.3330001-81", "112223330001-81", " 11222333000181", "12.ABC.345/01DE-35"})
    void recusaComMascaraOuEspaco(String informado) {
        var e = assertThrows(ParametroInvalidoException.class, () -> Cnpj.de(informado));
        assertEquals("cnpj", e.getCampo());
        assertEquals(FORMATO_INVALIDO, e.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"11222333000182", "11222333000191", "12ABC34501DE36"})
    void recusaDigitoVerificadorErrado(String informado) {
        var e = assertThrows(ParametroInvalidoException.class, () -> Cnpj.de(informado));
        assertEquals("cnpj", e.getCampo());
        assertEquals("cnpj com dígito verificador inválido", e.getMessage());
    }

    // letra só vale nas 12 primeiras posições; os dígitos verificadores são sempre numéricos
    @ParameterizedTest
    @ValueSource(strings = {"1122233300018", "112223330001811", "112223330001A1", "11#22233300018"})
    void recusaTamanhoOuCaractereInvalido(String informado) {
        var e = assertThrows(ParametroInvalidoException.class, () -> Cnpj.de(informado));
        assertEquals(FORMATO_INVALIDO, e.getMessage());
    }

    @Test
    void recusaDigitosTodosIguais() {
        assertThrows(ParametroInvalidoException.class, () -> Cnpj.de("00000000000000"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void recusaVazio(String informado) {
        var e = assertThrows(ParametroInvalidoException.class, () -> Cnpj.de(informado));
        assertEquals(FORMATO_INVALIDO, e.getMessage());
    }
}
