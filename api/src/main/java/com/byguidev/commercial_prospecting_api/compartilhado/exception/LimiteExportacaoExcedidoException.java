package com.byguidev.commercial_prospecting_api.compartilhado.exception;

import lombok.Getter;

// o resultado da busca passa do limite de exportação (RN05.6); vira 422. informa o limite, não o total (decisão 0005)
@Getter
public class LimiteExportacaoExcedidoException extends RuntimeException {
    private final int limite;

    public LimiteExportacaoExcedidoException(int limite) {
        super("o resultado passa do limite de exportação de " + limite + " estabelecimentos; refine os filtros");
        this.limite = limite;
    }
}
