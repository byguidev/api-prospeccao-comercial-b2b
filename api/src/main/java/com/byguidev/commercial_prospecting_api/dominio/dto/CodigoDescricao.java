package com.byguidev.commercial_prospecting_api.dominio.dto;

import com.byguidev.commercial_prospecting_api.compartilhado.constant.CodigoDescricaoEnum;

import java.util.Map;

// código de uma tabela de domínio junto com a descrição dele, ex.: {"codigo": "7107", "descricao": "SAO PAULO"}
public record CodigoDescricao(String codigo, String descricao) {

    // sem código, o campo inteiro é nulo; código sem descrição conhecida mantém o código e sai com descrição nula
    public static CodigoDescricao de(String codigo, Map<String, String> descricoes) {
        if (codigo == null || codigo.isBlank()) {
            return null;
        }
        return new CodigoDescricao(codigo, descricoes.get(codigo));
    }

    // enums carregam a própria descrição, então não dependem de consulta ao banco
    public static CodigoDescricao de(CodigoDescricaoEnum constante) {
        return constante == null ? null : new CodigoDescricao(constante.getCodigo(), constante.getDescricao());
    }
}
