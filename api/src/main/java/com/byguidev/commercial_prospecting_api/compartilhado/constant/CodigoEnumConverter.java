package com.byguidev.commercial_prospecting_api.compartilhado.constant;

import jakarta.persistence.AttributeConverter;
import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// converte um enum para o código (string) gravado na coluna, e o contrário.
// cada enum precisa de um converter filho anotado com @Converter(autoApply = true).
@Slf4j
public abstract class CodigoEnumConverter <E extends Enum<E> & CodigoEnum> implements AttributeConverter<E, String> {
    // códigos desconhecidos já avisados no log, para um código novo da Receita não repetir o aviso a cada linha lida
    private static final Set<String> AVISADOS = ConcurrentHashMap.newKeySet();

    private final Class<E> tipo;

    protected CodigoEnumConverter(Class<E> tipo) {
        this.tipo = tipo;
    }

    @Override
    public String convertToDatabaseColumn(E constante) {
        if (constante == null) {
            return null;
        }
        return constante.getCodigo();
    }

    @Override
    public E convertToEntityAttribute(String codigo) {
        // coluna vazia vira null em vez de erro
        if (codigo == null || codigo.isBlank()) {
            return null;
        }

        String codigoLimpo = codigo.trim();

        // código que o enum não conhece (a Receita criou um novo, por exemplo): o campo sai nulo e o log avisa, em vez de
        // uma linha derrubar a página inteira com 500 (RN01.9)
        return Arrays.stream(tipo.getEnumConstants())
                .filter(constante -> constante.getCodigo().equals(codigoLimpo))
                .findFirst()
                .orElseGet(() -> {
                    if (AVISADOS.add(tipo.getSimpleName() + ":" + codigoLimpo)) {
                        log.warn("Código '{}' não existe em {}; o campo sai nulo", codigoLimpo, tipo.getSimpleName());
                    }
                    return null;
                });
    }
}
