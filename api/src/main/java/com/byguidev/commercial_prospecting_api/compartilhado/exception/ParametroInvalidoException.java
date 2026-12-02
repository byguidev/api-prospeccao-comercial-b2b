package com.byguidev.commercial_prospecting_api.compartilhado.exception;

import lombok.Getter;

// parâmetro que não passa numa validação feita fora do bean validation (ex.: dígito verificador do cnpj); vira 400
@Getter
public class ParametroInvalidoException extends RuntimeException {
    private final String campo;

    public ParametroInvalidoException(String campo, String mensagem) {
        super(mensagem);
        this.campo = campo;
    }
}
