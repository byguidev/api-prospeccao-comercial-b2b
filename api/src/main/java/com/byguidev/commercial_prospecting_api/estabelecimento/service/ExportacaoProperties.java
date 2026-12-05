package com.byguidev.commercial_prospecting_api.estabelecimento.service;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

// prospeccao.exportacao.limite: máximo de estabelecimentos numa exportação em CSV (RN05.2)
@Validated
@ConfigurationProperties("prospeccao.exportacao")
public record ExportacaoProperties(
    @DefaultValue("50000") @Positive int limite
) {
}
