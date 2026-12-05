package com.byguidev.commercial_prospecting_api.compartilhado.exception;

// um parâmetro problemático, na lista "erros" da resposta de erro (RNF06)
public record CampoErro(String campo, String mensagem) {
}
