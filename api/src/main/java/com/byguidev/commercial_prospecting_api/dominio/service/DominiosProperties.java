package com.byguidev.commercial_prospecting_api.dominio.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

// prospeccao.dominios.cache-ttl: por quanto tempo cada tabela de códigos fica guardada em memória (RN04.3)
@ConfigurationProperties("prospeccao.dominios")
public record DominiosProperties(
    @DefaultValue("1h") Duration cacheTtl
) {
}
