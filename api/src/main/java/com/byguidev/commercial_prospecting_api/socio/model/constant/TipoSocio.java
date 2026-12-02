package com.byguidev.commercial_prospecting_api.socio.model.constant;

import com.byguidev.commercial_prospecting_api.compartilhado.constant.CodigoDescricaoEnum;
import lombok.Getter;

@Getter

public enum TipoSocio implements CodigoDescricaoEnum {
    PESSOA_JURIDICA("1", "Pessoa jurídica"),
    PESSOA_FISICA("2", "Pessoa física"),
    ESTRANGEIRO("3", "Estrangeiro");

    private final String codigo;
    private final String descricao;

    TipoSocio(String codigo, String descricao) {
        this.codigo = codigo;
        this.descricao = descricao;
    }
}
