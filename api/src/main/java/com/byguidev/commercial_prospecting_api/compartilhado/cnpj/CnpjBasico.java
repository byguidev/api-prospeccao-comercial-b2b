package com.byguidev.commercial_prospecting_api.compartilhado.cnpj;

import com.byguidev.commercial_prospecting_api.compartilhado.exception.ParametroInvalidoException;

import java.util.Locale;
import java.util.regex.Pattern;

// cnpj básico: as 8 primeiras posições do cnpj, que identificam a empresa (RN02.6).
// vai no caminho da url, sem máscara. não tem dígito verificador próprio, então só o formato é conferido.
// 00000000 é um cnpj básico real (banco do brasil), por isso caracteres repetidos não são recusados
public record CnpjBasico(String valor) {
    private static final String CAMPO = "cnpjBasico";
    private static final Pattern FORMATO = Pattern.compile("[0-9A-Z]{8}");

    // letra minúscula vale como maiúscula; qualquer problema vira 400 antes de consultar o banco
    public static CnpjBasico de(String informado) {
        String basico = informado == null ? "" : informado.toUpperCase(Locale.ROOT);
        if (!FORMATO.matcher(basico).matches()) {
            throw new ParametroInvalidoException(CAMPO, "cnpj básico deve ter 8 caracteres, sem máscara");
        }
        return new CnpjBasico(basico);
    }
}
