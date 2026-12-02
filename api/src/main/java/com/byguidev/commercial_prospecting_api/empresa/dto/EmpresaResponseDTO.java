package com.byguidev.commercial_prospecting_api.empresa.dto;

import com.byguidev.commercial_prospecting_api.compartilhado.constant.CodigoEnum;
import com.byguidev.commercial_prospecting_api.dominio.dto.CodigoDescricao;
import com.byguidev.commercial_prospecting_api.empresa.model.Empresa;
import com.byguidev.commercial_prospecting_api.simples.model.Simples;

import java.time.LocalDate;
import java.util.Map;

public record EmpresaResponseDTO(
        String cnpjBasico,
        String razaoSocial,
        CodigoDescricao naturezaJuridica,
        CodigoDescricao qualificacaoResponsavel,
        Double capitalSocial,
        CodigoDescricao porteEmpresa,
        String enteFederativoResponsavel,
        SimplesDTO simples
) {
    public record SimplesDTO(
            String opcaoSimples,
            LocalDate dataOpcaoSimples,
            LocalDate dataExclusaoSimples,
            String opcaoMei,
            LocalDate dataOpcaoMei,
            LocalDate dataExclusaoMei
    ) {
    }

    // códigos de tabelas de domínio saem com a descrição, que vem de fora porque a entidade guarda só o código (RN02.3).
    // simples é nulo quando a empresa não tem registro (RN02.4)
    public EmpresaResponseDTO(Empresa e, Map<String, String> naturezas, Map<String, String> qualificacoes) {
        this(
                e.getCnpjBasico(),
                e.getRazaoSocial(),
                CodigoDescricao.de(e.getNaturezaJuridica(), naturezas),
                CodigoDescricao.de(e.getQualificacaoResponsavel(), qualificacoes),
                e.getCapitalSocial(),
                CodigoDescricao.de(e.getPorteEmpresa()),
                e.getEnteFederativoResponsavel(),
                toSimplesDTO(e.getSimples())
        );
    }

    private static SimplesDTO toSimplesDTO(Simples s) {
        if (s == null) {
            return null;
        }
        return new SimplesDTO(
                codigo(s.getOpcaoSimples()),
                s.getDataOpcaoSimples(),
                s.getDataExclusaoSimples(),
                codigo(s.getOpcaoMei()),
                s.getDataOpcaoMei(),
                s.getDataExclusaoMei()
        );
    }

    private static String codigo(CodigoEnum constante) {
        return constante == null ? null : constante.getCodigo();
    }
}
