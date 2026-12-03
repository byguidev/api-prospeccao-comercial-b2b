package com.byguidev.commercial_prospecting_api.dominio.service;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

// forma comparável de um texto: sem acento, em maiúsculas e com um espaço só entre as palavras.
// as descrições da receita misturam "SAO PAULO" e "Transporte rodoviário", e o usuário digita de qualquer jeito
final class TextoBusca {
    private static final Pattern ACENTOS = Pattern.compile("\\p{M}+");
    private static final Pattern ESPACOS = Pattern.compile("\\s+");

    private TextoBusca() {
    }

    // NFD separa a letra do acento ("ã" vira "a" + "~"), e o acento é removido; ç vira c do mesmo jeito
    static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String semAcento = ACENTOS.matcher(Normalizer.normalize(texto, Normalizer.Form.NFD)).replaceAll("");
        return ESPACOS.matcher(semAcento.trim()).replaceAll(" ").toUpperCase(Locale.ROOT);
    }
}
