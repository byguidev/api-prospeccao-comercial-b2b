package com.byguidev.commercial_prospecting_api.socio.dto;

import com.byguidev.commercial_prospecting_api.dominio.dto.CodigoDescricao;
import com.byguidev.commercial_prospecting_api.socio.model.Socio;

import java.time.LocalDate;
import java.util.Map;

public record SocioResponseDTO(
        CodigoDescricao identificadorSocio,
        String nomeSocioRazaoSocial,
        String cpfCnpjSocio,
        CodigoDescricao qualificacaoSocio,
        LocalDate dataEntradaSociedade,
        CodigoDescricao faixaEtaria,
        CodigoDescricao pais,
        RepresentanteLegalDTO representanteLegal
) {
    public record RepresentanteLegalDTO(
            String cpf,
            String nome,
            CodigoDescricao qualificacao
    ) {
    }

    // o cpf já vem mascarado da receita (***123456**) e sai como veio, sem tentar reconstituí-lo (RN03.3).
    // qualificação do sócio e do representante usam a mesma tabela de qualificações.
    public SocioResponseDTO(Socio s, Map<String, String> qualificacoes, Map<String, String> paises) {
        this(
                CodigoDescricao.de(s.getIdentificadorSocio()),
                s.getNomeSocioRazaoSocial(),
                s.getCpfCnpjSocio(),
                CodigoDescricao.de(s.getQualificacaoSocio(), qualificacoes),
                s.getDataEntradaSociedade(),
                CodigoDescricao.de(s.getFaixaEtaria()),
                CodigoDescricao.de(s.getPais(), paises),
                toRepresentanteLegalDTO(s, qualificacoes)
        );
    }

    // sem representante a receita manda cpf "***000000**", nome vazio e qualificação "00";
    // o nome é o que diz se há representante, e sem ele o bloco inteiro sai nulo
    private static RepresentanteLegalDTO toRepresentanteLegalDTO(Socio s, Map<String, String> qualificacoes) {
        if (s.getNomeRepresentante() == null || s.getNomeRepresentante().isBlank()) {
            return null;
        }
        return new RepresentanteLegalDTO(
                s.getRepresentanteLegal(),
                s.getNomeRepresentante(),
                CodigoDescricao.de(s.getQualificacaoRepresentanteLegal(), qualificacoes)
        );
    }
}
