package com.byguidev.commercial_prospecting_api.empresa.dto;

import com.byguidev.commercial_prospecting_api.dominio.dto.CodigoDescricao;
import com.byguidev.commercial_prospecting_api.empresa.dto.EmpresaResponseDTO.SimplesDTO;
import com.byguidev.commercial_prospecting_api.empresa.model.Empresa;
import com.byguidev.commercial_prospecting_api.empresa.model.constant.PorteEmpresa;
import com.byguidev.commercial_prospecting_api.simples.model.Simples;
import com.byguidev.commercial_prospecting_api.simples.model.constant.OpcaoSN;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EmpresaResponseDTOTest {
    private static final Map<String, String> NATUREZAS = Map.of("2062", "SOCIEDADE EMPRESARIA LIMITADA");
    private static final Map<String, String> QUALIFICACOES = Map.of("49", "SOCIO-ADMINISTRADOR");

    private static Empresa empresaCompleta() {
        var simples = new Simples();
        simples.setOpcaoSimples(OpcaoSN.SIM);
        simples.setDataOpcaoSimples(LocalDate.of(2018, 1, 1));
        simples.setDataExclusaoSimples(LocalDate.of(2020, 1, 1));
        simples.setOpcaoMei(OpcaoSN.NAO);
        simples.setDataOpcaoMei(LocalDate.of(2018, 2, 1));
        simples.setDataExclusaoMei(LocalDate.of(2019, 2, 1));

        var empresa = new Empresa();
        empresa.setCnpjBasico("12345678");
        empresa.setPorteEmpresa(PorteEmpresa.MICROEMPRESA);
        empresa.setSimples(simples);
        empresa.setRazaoSocial("ACME LTDA");
        empresa.setNaturezaJuridica("2062");
        empresa.setQualificacaoResponsavel("49");
        empresa.setCapitalSocial(10000.0);
        empresa.setEnteFederativoResponsavel("UNIAO");
        return empresa;
    }

    @Test
    void mapeiaTodosOsCamposDaEmpresaEDoSimples() {
        var esperado = new EmpresaResponseDTO("12345678", "ACME LTDA",
                new CodigoDescricao("2062", "SOCIEDADE EMPRESARIA LIMITADA"),
                new CodigoDescricao("49", "SOCIO-ADMINISTRADOR"), 10000.0,
                new CodigoDescricao("01", "Microempresa"), "UNIAO",
                new SimplesDTO("S", LocalDate.of(2018, 1, 1), LocalDate.of(2020, 1, 1),
                        "N", LocalDate.of(2018, 2, 1), LocalDate.of(2019, 2, 1)));

        assertEquals(esperado, new EmpresaResponseDTO(empresaCompleta(), NATUREZAS, QUALIFICACOES));
    }

    @Test
    void semDescricoesConhecidasMantemOsCodigosComDescricaoNula() {
        var dto = new EmpresaResponseDTO(empresaCompleta(), Map.of(), Map.of());

        assertEquals(new CodigoDescricao("2062", null), dto.naturezaJuridica());
        assertEquals(new CodigoDescricao("49", null), dto.qualificacaoResponsavel());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void codigoNuloOuEmBrancoDeixaOCampoNulo(String codigo) {
        var empresa = empresaCompleta();
        empresa.setNaturezaJuridica(codigo);
        empresa.setQualificacaoResponsavel(codigo);

        var dto = new EmpresaResponseDTO(empresa, NATUREZAS, QUALIFICACOES);
        assertNull(dto.naturezaJuridica());
        assertNull(dto.qualificacaoResponsavel());
    }

    // RN02.4: sem registro no simples não é erro, o bloco sai nulo
    @Test
    void empresaSemSimplesTemSimplesNulo() {
        var empresa = empresaCompleta();
        empresa.setSimples(null);

        assertNull(new EmpresaResponseDTO(empresa, NATUREZAS, QUALIFICACOES).simples());
    }

    @Test
    void porteEOpcoesDoSimplesNulosViramNulos() {
        var empresa = empresaCompleta();
        empresa.setPorteEmpresa(null);
        empresa.getSimples().setOpcaoSimples(null);
        empresa.getSimples().setOpcaoMei(null);

        var dto = new EmpresaResponseDTO(empresa, NATUREZAS, QUALIFICACOES);
        assertNull(dto.porteEmpresa());
        assertNull(dto.simples().opcaoSimples());
        assertNull(dto.simples().opcaoMei());
    }
}
