package com.byguidev.commercial_prospecting_api.dominio.service;

import com.byguidev.commercial_prospecting_api.dominio.model.Dominio;
import com.byguidev.commercial_prospecting_api.dominio.repository.DominioRepository;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// descrições de uma tabela de domínio para um conjunto de códigos, indexadas pelo código
public final class DescricoesDominio {
    private DescricoesDominio() {
    }

    // uma consulta por tabela, só com os códigos pedidos; sem nenhum código, a tabela não é consultada
    public static Map<String, String> de(DominioRepository<?> repository, Stream<String> codigos) {
        List<String> distintos = codigos.filter(c -> c != null && !c.isBlank()).distinct().toList();
        if (distintos.isEmpty()) {
            return Map.of();
        }
        return repository.findAllById(distintos).stream()
                .filter(d -> d.getDescricao() != null)
                .collect(Collectors.toMap(Dominio::getCodigo, Dominio::getDescricao, (a, b) -> a));
    }
}
