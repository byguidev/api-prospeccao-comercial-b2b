package com.byguidev.commercial_prospecting_api.empresa.model.constant;

import com.byguidev.commercial_prospecting_api.compartilhado.constant.CodigoDescricaoEnum;
import lombok.Getter;

@Getter

public enum PorteEmpresa implements CodigoDescricaoEnum {
    NAO_INFORMADO("00", "Não informado"),
    MICROEMPRESA("01", "Microempresa"),
    EMPRESA_PEQUENO_PORTE("03", "Empresa de pequeno porte"),
    DEMAIS("05", "Demais");

    private final String codigo;
    private final String descricao;

    PorteEmpresa(String codigo, String descricao) {
        this.codigo = codigo;
        this.descricao = descricao;
    }
}
