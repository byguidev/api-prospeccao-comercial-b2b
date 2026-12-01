package com.byguidev.commercial_prospecting_api.compartilhado.paginacao;

import org.springframework.data.domain.Slice;

import java.util.List;

// resposta paginada sem total: só diz se existe uma próxima página, o que dispensa o count(*) das buscas
public record FatiaResponse<T>(
    List<T> conteudo,
    int pagina,
    int tamanho,
    boolean temProxima
) {
    public static <T> FatiaResponse<T> de(Slice<T> slice) {
        return new FatiaResponse<>(slice.getContent(), slice.getNumber(), slice.getSize(), slice.hasNext());
    }
}
