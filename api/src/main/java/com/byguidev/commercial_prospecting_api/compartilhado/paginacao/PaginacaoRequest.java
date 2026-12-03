package com.byguidev.commercial_prospecting_api.compartilhado.paginacao;

import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

// página e tamanho pedidos pelo cliente. não informado usa o padrão; tamanho acima do máximo é limitado (RNF02).
public record PaginacaoRequest(
    @Min(value = 0, message = "page deve ser >= 0")
    Integer page,

    @Min(value = 1, message = "size deve ser >= 1")
    Integer size
) {
    // único lugar com a regra do tamanho de página: o tamanho aplicado aparece no campo tamanho da resposta
    public Pageable paraPageable(PaginacaoProperties limites, Sort ordem) {
        int pagina = page == null ? 0 : page;
        int tamanho = size == null ? limites.tamanhoPadrao() : size;
        return PageRequest.of(pagina, Math.min(tamanho, limites.tamanhoMaximo()), ordem);
    }
}
