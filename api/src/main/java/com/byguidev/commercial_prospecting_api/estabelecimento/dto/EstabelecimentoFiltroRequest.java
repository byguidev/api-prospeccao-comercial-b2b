package com.byguidev.commercial_prospecting_api.estabelecimento.dto;

import com.byguidev.commercial_prospecting_api.empresa.model.constant.PorteEmpresa;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.constant.MatrizFilial;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.constant.SituacaoCadastral;
import com.byguidev.commercial_prospecting_api.simples.model.constant.OpcaoSN;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

// filtros da busca de estabelecimentos. campo não informado não filtra.
public record EstabelecimentoFiltroRequest(
    PorteEmpresa porteEmpresa,

    @Pattern(regexp = "\\d{7}", message = "cnae deve ter 7 dígitos")
    String cnaeFiscalPrincipal,

    @Size(max = 10, message = "máximo de 10 cnaes secundários")
    List<String> cnaeFiscalSecundaria,

    @Pattern(regexp = "(?i)[a-z]{2}", message = "uf deve ter 2 letras")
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
    String naturezaJuridica,

    @Min(value = 1, message = "size deve ser >= 1")
    @Max(value = 100, message = "size deve ser <= 100")
    Integer size,

    @Min(value = 0, message = "page deve ser >= 0")
    Integer page
) {
    public EstabelecimentoFiltroRequest {
        // exceção: sem situação informada, busca só os ativos
        if (situacaoCadastral == null) situacaoCadastral = SituacaoCadastral.ATIVA;
    }
}