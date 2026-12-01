package com.byguidev.commercial_prospecting_api.compartilhado.constant;

import com.byguidev.commercial_prospecting_api.empresa.model.constant.PorteEmpresa;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.constant.MatrizFilial;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.constant.SituacaoCadastral;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertFalse;

// toda constante devolvida com descrição precisa ter uma, senão a resposta sairia com descricao nula
class CodigoDescricaoEnumTest {
    @ParameterizedTest
    @EnumSource(PorteEmpresa.class)
    void porteEmpresaTemDescricao(PorteEmpresa constante) {
        assertFalse(constante.getDescricao().isBlank());
    }

    @ParameterizedTest
    @EnumSource(MatrizFilial.class)
    void matrizFilialTemDescricao(MatrizFilial constante) {
        assertFalse(constante.getDescricao().isBlank());
    }

    @ParameterizedTest
    @EnumSource(SituacaoCadastral.class)
    void situacaoCadastralTemDescricao(SituacaoCadastral constante) {
        assertFalse(constante.getDescricao().isBlank());
    }
}
