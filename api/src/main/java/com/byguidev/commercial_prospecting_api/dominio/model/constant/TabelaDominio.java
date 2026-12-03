package com.byguidev.commercial_prospecting_api.dominio.model.constant;

import com.byguidev.commercial_prospecting_api.compartilhado.exception.RecursoNaoEncontradoException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

// tabelas de códigos consultáveis no RF04 (RN04.1), com o nome que vai no caminho da url
@Getter
@RequiredArgsConstructor
public enum TabelaDominio {
    CNAES("cnaes"),
    MUNICIPIOS("municipios"),
    NATUREZAS("naturezas"),
    QUALIFICACOES("qualificacoes"),
    PAISES("paises"),
    MOTIVOS("motivos");

    private final String caminho;

    // nome fora da lista é recurso inexistente (404); a mensagem traz os nomes válidos para quem integra se achar
    public static TabelaDominio doCaminho(String informado) {
        String caminho = informado == null ? "" : informado.trim().toLowerCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(t -> t.caminho.equals(caminho))
                .findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException("tabela",
                        "tabela inexistente; use uma de: " + nomesValidos()));
    }

    private static String nomesValidos() {
        return Arrays.stream(values()).map(TabelaDominio::getCaminho).collect(Collectors.joining(", "));
    }
}
