package com.byguidev.commercial_prospecting_api.estabelecimento.dto;

import com.byguidev.commercial_prospecting_api.empresa.model.constant.PorteEmpresa;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.constant.MatrizFilial;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.constant.SituacaoCadastral;
import com.byguidev.commercial_prospecting_api.simples.model.constant.OpcaoSN;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

// filtros da busca de estabelecimentos. campo não informado não filtra.
public record EstabelecimentoFiltroRequest(
    PorteEmpresa porteEmpresa,

    @Pattern(regexp = "\\d{7}", message = "cnae deve ter 7 dígitos")
    String cnaeFiscalPrincipal,

    // cada item também precisa ter 7 dígitos: um valor curto viraria um like que casa com quase tudo
    @Size(max = 10, message = "máximo de 10 cnaes secundários")
    List<@Pattern(regexp = "\\d{7}", message = "cnae secundário deve ter 7 dígitos") String> cnaeFiscalSecundaria,

    // as 27 ufs mais EX (exterior), que a receita usa para estabelecimentos fora do país.
    // a uf chega aqui já normalizada pelo construtor (sem espaços e em maiúsculas).
    @Pattern(
        regexp = "AC|AL|AP|AM|BA|CE|DF|ES|GO|MA|MT|MS|MG|PA|PB|PR|PE|PI|RJ|RN|RS|RO|RR|SC|SP|SE|TO|EX",
        message = "uf inexistente"
    )
    String uf,

    @Pattern(regexp = "\\d{4}", message = "município deve ter 4 dígitos")
    String municipio,

    SituacaoCadastral situacaoCadastral,
    MatrizFilial matrizFilial,

    @Positive(message = "o capital social deve ser positivo")
    Double capitalSocialDe,

    @Positive(message = "o capital social deve ser positivo")
    Double capitalSocialAte,

    @Past(message = "a data deve estar no passado")
    LocalDate dataInicioAtividadeDe,

    @PastOrPresent(message = "a data deve estar no presente ou passado")
    LocalDate dataInicioAtividadeAte,

    OpcaoSN opcaoMei,
    OpcaoSN opcaoSimples,

    @Pattern(regexp = "\\d{4}", message = "natureza jurídica deve ter 4 dígitos")
    String naturezaJuridica
) {
    public EstabelecimentoFiltroRequest {
        // exceção: sem situação informada, busca só os ativos
        if (situacaoCadastral == null) situacaoCadastral = SituacaoCadastral.ATIVA;
        // uf em branco não filtra; informada, é comparada sem espaços e em maiúsculas
        uf = (uf == null || uf.isBlank()) ? null : uf.trim().toUpperCase(Locale.ROOT);
    }

    // os intervalos só são conferidos quando os dois extremos foram informados
    @AssertTrue(message = "capitalSocialAte deve ser maior ou igual a capitalSocialDe")
    public boolean isCapitalSocialValido() {
        return capitalSocialDe == null || capitalSocialAte == null || capitalSocialDe <= capitalSocialAte;
    }

    @AssertTrue(message = "dataInicioAtividadeAte deve ser igual ou posterior a dataInicioAtividadeDe")
    public boolean isDataInicioAtividadeValida() {
        return dataInicioAtividadeDe == null || dataInicioAtividadeAte == null
                || !dataInicioAtividadeDe.isAfter(dataInicioAtividadeAte);
    }
}