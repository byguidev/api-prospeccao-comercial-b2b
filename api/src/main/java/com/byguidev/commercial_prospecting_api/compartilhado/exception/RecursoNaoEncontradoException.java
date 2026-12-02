package com.byguidev.commercial_prospecting_api.compartilhado.exception;

import lombok.Getter;

// parâmetro válido que não corresponde a nada na base (ex.: cnpj inexistente); vira 404
@Getter
public class RecursoNaoEncontradoException extends RuntimeException {
    private final String campo;

    public RecursoNaoEncontradoException(String campo, String mensagem) {
        super(mensagem);
        this.campo = campo;
    }
}
