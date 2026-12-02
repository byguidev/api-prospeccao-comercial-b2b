package com.byguidev.commercial_prospecting_api.compartilhado.cnpj;

import com.byguidev.commercial_prospecting_api.compartilhado.exception.ParametroInvalidoException;

import java.util.Locale;
import java.util.regex.Pattern;

// cnpj completo, sem máscara e com os dígitos verificadores conferidos (RN02.1 e RN02.2).
// o cnpj chega no caminho da url, por isso não aceita máscara: a barra dela mudaria a rota.
// aceita o formato alfanumérico adotado pela receita em 2026: as 12 primeiras posições podem ter letras e
// os 2 dígitos verificadores continuam numéricos. para cnpj só com números o cálculo é o tradicional.
public record Cnpj(String basico, String ordem, String dv) {
    private static final String CAMPO = "cnpj";
    private static final Pattern FORMATO = Pattern.compile("[0-9A-Z]{12}[0-9]{2}");
    private static final int[] PESOS_DV1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_DV2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    // valida sem normalizar a máscara (ponto, barra ou traço são recusados); letra minúscula vale como maiúscula.
    // qualquer problema vira 400 antes de consultar o banco
    public static Cnpj de(String informado) {
        String cnpj = informado == null ? "" : informado.toUpperCase(Locale.ROOT);
        if (!FORMATO.matcher(cnpj).matches()) {
            throw new ParametroInvalidoException(CAMPO, "cnpj deve ter 14 caracteres, sem máscara");
        }
        // 00000000000000, 11111111111111... passam no cálculo, mas não são cnpjs
        if (cnpj.chars().distinct().count() == 1 || !dvConfere(cnpj)) {
            throw new ParametroInvalidoException(CAMPO, "cnpj com dígito verificador inválido");
        }
        return new Cnpj(cnpj.substring(0, 8), cnpj.substring(8, 12), cnpj.substring(12));
    }

    private static boolean dvConfere(String cnpj) {
        return cnpj.charAt(12) - '0' == calcularDv(cnpj, PESOS_DV1)
                && cnpj.charAt(13) - '0' == calcularDv(cnpj, PESOS_DV2);
    }

    // cada caractere vale o código ASCII menos 48: '0' a '9' valem 0 a 9, 'A' a 'Z' valem 17 a 42
    private static int calcularDv(String cnpj, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) {
            soma += (cnpj.charAt(i) - '0') * pesos[i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
