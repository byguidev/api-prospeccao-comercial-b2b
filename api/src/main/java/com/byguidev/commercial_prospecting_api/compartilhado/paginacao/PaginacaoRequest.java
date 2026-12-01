package com.byguidev.commercial_prospecting_api.compartilhado.paginacao;

import jakarta.validation.constraints.Min;

// página e tamanho pedidos pelo cliente. não informado usa o padrão; tamanho acima do máximo é limitado no service.
public record PaginacaoRequest(
    @Min(value = 0, message = "page deve ser >= 0")
    Integer page,

    @Min(value = 1, message = "size deve ser >= 1")
    Integer size
) {
}
