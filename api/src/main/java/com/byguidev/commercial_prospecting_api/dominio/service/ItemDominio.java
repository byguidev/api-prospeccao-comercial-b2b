package com.byguidev.commercial_prospecting_api.dominio.service;

import com.byguidev.commercial_prospecting_api.dominio.dto.CodigoDescricao;
import com.byguidev.commercial_prospecting_api.dominio.model.Dominio;

// item de uma tabela de códigos pronto para a busca: a descrição normalizada é calculada uma vez, ao encher o cache
record ItemDominio(CodigoDescricao codigoDescricao, String descricaoNormalizada) {

    static ItemDominio de(Dominio dominio) {
        return de(dominio.getCodigo(), dominio.getDescricao());
    }

    static ItemDominio de(String codigo, String descricao) {
        return new ItemDominio(new CodigoDescricao(codigo, descricao), TextoBusca.normalizar(descricao));
    }

    // item sem descrição tem descrição normalizada vazia, então nunca casa com um termo de busca
    boolean contem(String termoNormalizado) {
        return descricaoNormalizada.contains(termoNormalizado);
    }
}
