package com.byguidev.commercial_prospecting_api.estabelecimento.model.constant;

import com.byguidev.commercial_prospecting_api.compartilhado.constant.CodigoDescricaoEnum;
import lombok.Getter;

@Getter

public enum MatrizFilial implements CodigoDescricaoEnum {
    MATRIZ("1", "Matriz"),
    FILIAL("2", "Filial");

    private final String codigo;
    private final String descricao;

    MatrizFilial(String codigo, String descricao) {
        this.codigo = codigo;
        this.descricao = descricao;
    }
}
