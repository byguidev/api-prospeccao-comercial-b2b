package com.byguidev.commercial_prospecting_api.compartilhado.constant;

import com.byguidev.commercial_prospecting_api.empresa.model.constant.PorteEmpresa;
import com.byguidev.commercial_prospecting_api.empresa.model.constant.PorteEmpresaConverter;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.constant.MatrizFilial;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.constant.MatrizFilialConverter;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.constant.SituacaoCadastral;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.constant.SituacaoCadastralConverter;
import com.byguidev.commercial_prospecting_api.simples.model.constant.OpcaoSN;
import com.byguidev.commercial_prospecting_api.simples.model.constant.OpcaoSNConverter;
import com.byguidev.commercial_prospecting_api.socio.model.constant.FaixaEtaria;
import com.byguidev.commercial_prospecting_api.socio.model.constant.FaixaEtariaConverter;
import com.byguidev.commercial_prospecting_api.socio.model.constant.TipoSocio;
import com.byguidev.commercial_prospecting_api.socio.model.constant.TipoSocioConverter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// a classe base é abstrata, então os casos gerais usam o converter de SituacaoCadastral
class CodigoEnumConverterTest {
    private final SituacaoCadastralConverter converter = new SituacaoCadastralConverter();

    @Test
    void convertToDatabaseColumnDevolveOCodigo() {
        assertEquals("02", converter.convertToDatabaseColumn(SituacaoCadastral.ATIVA));
    }

    @Test
    void convertToDatabaseColumnComNullDevolveNull() {
        assertNull(converter.convertToDatabaseColumn(null));
    }

    @Test
    void convertToEntityAttributeDevolveAConstante() {
        assertSame(SituacaoCadastral.BAIXADA, converter.convertToEntityAttribute("08"));
    }

    @Test
    void convertToEntityAttributeIgnoraEspacos() {
        assertSame(SituacaoCadastral.ATIVA, converter.convertToEntityAttribute(" 02 "));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void convertToEntityAttributeNuloOuEmBrancoDevolveNull(String codigo) {
        assertNull(converter.convertToEntityAttribute(codigo));
    }

    @Test
    void codigoInexistenteLancaIllegalArgumentException() {
        var erro = assertThrows(IllegalArgumentException.class, () -> converter.convertToEntityAttribute("99"));
        assertTrue(erro.getMessage().contains("'99'"));
        assertTrue(erro.getMessage().contains("SituacaoCadastral"));
    }

    static Stream<Arguments> converters() {
        return Stream.of(
                Arguments.of(new PorteEmpresaConverter(), PorteEmpresa.class),
                Arguments.of(new MatrizFilialConverter(), MatrizFilial.class),
                Arguments.of(new SituacaoCadastralConverter(), SituacaoCadastral.class),
                Arguments.of(new OpcaoSNConverter(), OpcaoSN.class),
                Arguments.of(new FaixaEtariaConverter(), FaixaEtaria.class),
                Arguments.of(new TipoSocioConverter(), TipoSocio.class)
        );
    }

    // a volta devolver a mesma constante também garante que nenhum enum repete código
    @ParameterizedTest
    @MethodSource("converters")
    @SuppressWarnings({"unchecked", "rawtypes"})
    void todosOsConvertersFazemIdaEVolta(CodigoEnumConverter converter, Class<? extends Enum<?>> tipo) {
        for (Enum<?> constante : tipo.getEnumConstants()) {
            String codigo = converter.convertToDatabaseColumn(constante);
            assertSame(constante, converter.convertToEntityAttribute(codigo));
        }
    }
}
