package com.byguidev.commercial_prospecting_api.socio.model.constant;

import com.byguidev.commercial_prospecting_api.compartilhado.constant.CodigoDescricaoEnum;
import lombok.Getter;

@Getter

public enum FaixaEtaria implements CodigoDescricaoEnum {
    NAO_SE_APLICA("0", "Não se aplica"),
    DE_0_A_12_ANOS("1", "0 a 12 anos"),
    DE_13_A_20_ANOS("2", "13 a 20 anos"),
    DE_21_A_30_ANOS("3", "21 a 30 anos"),
    DE_31_A_40_ANOS("4", "31 a 40 anos"),
    DE_41_A_50_ANOS("5", "41 a 50 anos"),
    DE_51_A_60_ANOS("6", "51 a 60 anos"),
    DE_61_A_70_ANOS("7", "61 a 70 anos"),
    DE_71_A_80_ANOS("8", "71 a 80 anos"),
    MAIS_DE_80_ANOS("9", "Mais de 80 anos");

    private final String codigo;
    private final String descricao;

    FaixaEtaria(String codigo, String descricao) {
        this.codigo = codigo;
        this.descricao = descricao;
    }
}
