package com.byguidev.commercial_prospecting_api.estabelecimento.dto;

import com.byguidev.commercial_prospecting_api.dominio.dto.CodigoDescricao;
import com.byguidev.commercial_prospecting_api.empresa.model.Empresa;
import com.byguidev.commercial_prospecting_api.empresa.model.constant.PorteEmpresa;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoResponseDTO.ContatoDTO;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoResponseDTO.EmpresaDTO;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoResponseDTO.EnderecoDTO;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoResponseDTO.SimplesDTO;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.Estabelecimento;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.constant.MatrizFilial;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.constant.SituacaoCadastral;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.embedded.Contato;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.embedded.Endereco;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.embedded.EstabelecimentoId;
import com.byguidev.commercial_prospecting_api.simples.model.Simples;
import com.byguidev.commercial_prospecting_api.simples.model.constant.OpcaoSN;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EstabelecimentoResponseDTOTest {

    // 6203100 fica de fora de propósito, para conferir o código sem descrição
    private static final Descricoes DESCRICOES = new Descricoes(
            Map.of("6201501", "DESENVOLVIMENTO SOB ENCOMENDA", "6202300", "CUSTOMIZAVEL"),
            Map.of("00", "SEM MOTIVO"),
            Map.of("7107", "SAO PAULO"),
            Map.of("2062", "SOCIEDADE EMPRESARIA LIMITADA"),
            Map.of("105", "BRASIL"),
            Map.of("49", "SOCIO-ADMINISTRADOR")
    );

    private static Estabelecimento estabelecimentoCompleto() {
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

        var endereco = new Endereco();
        endereco.setTipoLogradouro("RUA");
        endereco.setLogradouro("DAS FLORES");
        endereco.setNumero("10");
        endereco.setComplemento("SALA 2");
        endereco.setBairro("CENTRO");
        endereco.setCep("01001000");
        endereco.setUf("SP");
        endereco.setMunicipio("7107");
        endereco.setPais("105");
        endereco.setNomeCidadeExterior("LISBOA");

        var contato = new Contato();
        contato.setDdd1("11");
        contato.setTelefone1("12345678");
        contato.setDdd2("21");
        contato.setTelefone2("87654321");
        contato.setDddFax("31");
        contato.setFax("11112222");
        contato.setCorreioEletronico("contato@acme.com");

        var e = new Estabelecimento();
        e.setId(new EstabelecimentoId("12345678", "0001", "95"));
        e.setEmpresa(empresa);
        e.setEndereco(endereco);
        e.setContato(contato);
        e.setIdentificadorMatrizFilial(MatrizFilial.MATRIZ);
        e.setNomeFantasia("ACME");
        e.setSituacaoCadastral(SituacaoCadastral.ATIVA);
        e.setDataSituacaoCadastral(LocalDate.of(2005, 3, 1));
        e.setMotivoSituacaoCadastral("00");
        e.setSituacaoEspecial("ESPECIAL");
        e.setDataSituacaoEspecial(LocalDate.of(2006, 4, 1));
        e.setDataInicioAtividade(LocalDate.of(2005, 3, 2));
        e.setCnaeFiscalPrincipal("6201501");
        e.setCnaeFiscalSecundaria("6202300,6203100");
        return e;
    }

    @Test
    void mapeiaTodosOsCamposDoEstabelecimento() {
        var esperado = new EstabelecimentoResponseDTO(
                "12.345.678/0001-95", new CodigoDescricao("1", "Matriz"), "ACME", new CodigoDescricao("02", "Ativa"),
                LocalDate.of(2005, 3, 1), new CodigoDescricao("00", "SEM MOTIVO"),
                "ESPECIAL", LocalDate.of(2006, 4, 1), LocalDate.of(2005, 3, 2),
                new CodigoDescricao("6201501", "DESENVOLVIMENTO SOB ENCOMENDA"),
                List.of(new CodigoDescricao("6202300", "CUSTOMIZAVEL"), new CodigoDescricao("6203100", null)),
                new EnderecoDTO("RUA", "DAS FLORES", "10", "SALA 2", "CENTRO", "01001000", "SP",
                        new CodigoDescricao("7107", "SAO PAULO"), new CodigoDescricao("105", "BRASIL"), "LISBOA"),
                new ContatoDTO("11", "12345678", "21", "87654321", "31", "11112222", "contato@acme.com"),
                new EmpresaDTO(new CodigoDescricao("01", "Microempresa"),
                        new SimplesDTO("S", LocalDate.of(2018, 1, 1), LocalDate.of(2020, 1, 1),
                                "N", LocalDate.of(2018, 2, 1), LocalDate.of(2019, 2, 1)),
                        "ACME LTDA", new CodigoDescricao("2062", "SOCIEDADE EMPRESARIA LIMITADA"),
                        new CodigoDescricao("49", "SOCIO-ADMINISTRADOR"), 10000.0, "UNIAO")
        );

        assertEquals(esperado, new EstabelecimentoResponseDTO(estabelecimentoCompleto(), DESCRICOES));
    }

    @Test
    void semDescricoesConhecidasMantemOsCodigosComDescricaoNula() {
        var dto = new EstabelecimentoResponseDTO(estabelecimentoCompleto(), Descricoes.NENHUMA);

        assertEquals(new CodigoDescricao("7107", null), dto.endereco().municipio());
        assertEquals(new CodigoDescricao("105", null), dto.endereco().pais());
        assertEquals(new CodigoDescricao("00", null), dto.motivoSituacaoCadastral());
        assertEquals(new CodigoDescricao("6201501", null), dto.cnaeFiscalPrincipal());
        assertEquals(new CodigoDescricao("2062", null), dto.empresa().naturezaJuridica());
        assertEquals(new CodigoDescricao("49", null), dto.empresa().qualificacaoResponsavel());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void codigoNuloOuEmBrancoDeixaOCampoNulo(String codigo) {
        var e = estabelecimentoCompleto();
        e.getEndereco().setMunicipio(codigo);
        e.getEndereco().setPais(codigo);
        e.setMotivoSituacaoCadastral(codigo);
        e.setCnaeFiscalPrincipal(codigo);
        e.getEmpresa().setNaturezaJuridica(codigo);
        e.getEmpresa().setQualificacaoResponsavel(codigo);

        var dto = new EstabelecimentoResponseDTO(e, DESCRICOES);
        assertNull(dto.endereco().municipio());
        assertNull(dto.endereco().pais());
        assertNull(dto.motivoSituacaoCadastral());
        assertNull(dto.cnaeFiscalPrincipal());
        assertNull(dto.empresa().naturezaJuridica());
        assertNull(dto.empresa().qualificacaoResponsavel());
    }

    @Test
    void cnaesSecundariosViramListaSemEspacosNemVazios() {
        var e = estabelecimentoCompleto();
        e.setCnaeFiscalSecundaria("6201501, 6202300,,6203100");

        assertEquals(List.of("6201501", "6202300", "6203100"),
                new EstabelecimentoResponseDTO(e, DESCRICOES).cnaeFiscalSecundaria().stream().map(CodigoDescricao::codigo).toList());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void cnaesSecundariosNulosOuEmBrancoViramListaVazia(String cnaes) {
        var e = estabelecimentoCompleto();
        e.setCnaeFiscalSecundaria(cnaes);

        assertTrue(new EstabelecimentoResponseDTO(e, DESCRICOES).cnaeFiscalSecundaria().isEmpty());
    }

    @Test
    void empresaSemSimplesTemSimplesNulo() {
        var e = estabelecimentoCompleto();
        e.getEmpresa().setSimples(null);

        assertNull(new EstabelecimentoResponseDTO(e, DESCRICOES).empresa().simples());
    }

    @Test
    void porteEOpcoesDoSimplesNulosViramNulos() {
        var e = estabelecimentoCompleto();
        e.getEmpresa().setPorteEmpresa(null);
        e.getEmpresa().getSimples().setOpcaoSimples(null);
        e.getEmpresa().getSimples().setOpcaoMei(null);

        var empresa = new EstabelecimentoResponseDTO(e, DESCRICOES).empresa();
        assertNull(empresa.porteEmpresa());
        assertNull(empresa.simples().opcaoSimples());
        assertNull(empresa.simples().opcaoMei());
    }

    @Test
    void empresaEnderecoEContatoNulosViramNulos() {
        var e = estabelecimentoCompleto();
        e.setEmpresa(null);
        e.setEndereco(null);
        e.setContato(null);

        var dto = new EstabelecimentoResponseDTO(e, DESCRICOES);
        assertNull(dto.empresa());
        assertNull(dto.endereco());
        assertNull(dto.contato());
    }

    // linha incompleta no banco não pode derrubar a busca inteira
    @Test
    void idSituacaoEMatrizFilialNulosViramNulos() {
        var e = estabelecimentoCompleto();
        e.setId(null);
        e.setSituacaoCadastral(null);
        e.setIdentificadorMatrizFilial(null);

        var dto = new EstabelecimentoResponseDTO(e, DESCRICOES);
        assertNull(dto.cnpj());
        assertNull(dto.situacaoCadastral());
        assertNull(dto.identificadorMatrizFilial());
    }
}
