package com.byguidev.commercial_prospecting_api.estabelecimento.model.constant;

import com.byguidev.commercial_prospecting_api.compartilhado.constant.CodigoDescricaoEnum;
import lombok.Getter;

@Getter

public enum SituacaoCadastral implements CodigoDescricaoEnum {
    NULA("01", "Nula"),
    ATIVA("02", "Ativa"),
    SUSPENSA("03", "Suspensa"),
    INAPTA("04", "Inapta"),
    BAIXADA("08", "Baixada");

    private final String codigo;
    private final String descricao;

    SituacaoCadastral(String codigo, String descricao) {
        this.codigo = codigo;
        this.descricao = descricao;
    }
}
