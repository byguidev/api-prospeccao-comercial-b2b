package com.byguidev.commercial_prospecting_api.compartilhado.paginacao;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

// tamanhos de página configuráveis em prospeccao.paginacao.* (application.properties)
@ConfigurationProperties("prospeccao.paginacao")
public record PaginacaoProperties(
    @DefaultValue("20") int tamanhoPadrao,
    @DefaultValue("100") int tamanhoMaximo
) {
}
