package com.byguidev.commercial_prospecting_api.estabelecimento.dto;

import com.byguidev.commercial_prospecting_api.dominio.dto.CodigoDescricao;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EstabelecimentoCsvTest {

    private static EstabelecimentoResponseDTO completo() {
        return new EstabelecimentoResponseDTO(
                "12345678", "0001", "95",
                new CodigoDescricao("1", "Matriz"),
                "LOJA \"CENTRAL\"; FILIAL",
                new CodigoDescricao("02", "Ativa"),
                LocalDate.of(2020, 1, 31),
                new CodigoDescricao("00", "SEM MOTIVO"),
                null, null,
                LocalDate.of(2019, 5, 2),
                new CodigoDescricao("6201501", "Desenvolvimento"),
                List.of(new CodigoDescricao("6202300", "Suporte"), new CodigoDescricao("6203100", null)),
                new EstabelecimentoResponseDTO.EnderecoDTO("RUA", "DAS FLORES", "10", "SALA 1\nANDAR 2", "CENTRO",
                        "01001000", "SP", new CodigoDescricao("7107", "SAO PAULO"), new CodigoDescricao("105", "BRASIL"), null),
                new EstabelecimentoResponseDTO.ContatoDTO("11", "30303030", null, null, null, null, "contato@x.com")
        );
    }

    private static String[] campos(String linha) {
        // só serve para linhas sem ";" ou quebras dentro de campos
        return linha.substring(0, linha.length() - 2).split(";", -1);
    }

    @Test
    void cabecalhoTemOMesmoNumeroDeColunasQueAsLinhas() {
        var dtoSimples = new EstabelecimentoResponseDTO("12345678", "0001", "95", null, null, null, null, null, null, null,
                null, null, List.of(), null, null);

        assertEquals(campos(EstabelecimentoCsv.cabecalho()).length, campos(EstabelecimentoCsv.linha(dtoSimples)).length);
    }

    @Test
    void cabecalhoSeparaCodigoEDescricaoEMontaOCnpj() {
        String[] cabecalho = campos(EstabelecimentoCsv.cabecalho());

        assertEquals("cnpj", cabecalho[0]);
        assertEquals("cnpj_basico", cabecalho[1]);
        assertTrue(List.of(cabecalho).containsAll(List.of("cnae_fiscal_principal_codigo", "cnae_fiscal_principal_descricao",
                "municipio_codigo", "municipio_descricao", "cnaes_secundarios", "email")));
    }

    @Test
    void linhaTemCnpjCompletoSemMascaraEMatrizESituacaoSoComDescricao() {
        String[] campos = campos(EstabelecimentoCsv.linha(new EstabelecimentoResponseDTO("12345678", "0001", "95",
                new CodigoDescricao("1", "Matriz"), null, new CodigoDescricao("02", "Ativa"),
                null, null, null, null, null, null, List.of(), null, null)));

        assertEquals("12345678000195", campos[0]);
        assertEquals("12345678", campos[1]);
        assertEquals("Matriz", campos[2]);
        assertEquals("Ativa", campos[4]);
    }

    @Test
    void camposComSeparadorAspaOuQuebraDeLinhaVaoEntreAspas() {
        String linha = EstabelecimentoCsv.linha(completo());

        assertTrue(linha.contains("\"LOJA \"\"CENTRAL\"\"; FILIAL\""));
        assertTrue(linha.contains("\"SALA 1\nANDAR 2\""));
        assertTrue(linha.endsWith("\r\n"));
    }

    @Test
    void cnaesSecundariosSaemSoComOsCodigosSeparadosPorVirgula() {
        assertTrue(EstabelecimentoCsv.linha(completo()).contains(";6202300,6203100;"));
    }

    @Test
    void datasSaemNoFormatoIsoEPaisEMunicipioEmDuasColunas() {
        String linha = EstabelecimentoCsv.linha(completo());

        assertTrue(linha.contains(";2020-01-31;"));
        assertTrue(linha.contains(";2019-05-02;"));
        assertTrue(linha.contains(";7107;SAO PAULO;105;BRASIL;"));
    }

    @Test
    void campoNuloOuBlocoAusenteViraCelulaVazia() {
        var semBlocos = new EstabelecimentoResponseDTO("12345678", "0001", "95", null, null, null, null, null, null, null,
                null, null, null, null, null);

        String[] campos = campos(EstabelecimentoCsv.linha(semBlocos));

        assertEquals("", campos[3]);
        assertEquals("", campos[campos.length - 1]);
    }

    @Test
    void escaparNaoMexeEmTextoSimplesENemEmEspacos() {
        assertEquals(" TEXTO ", EstabelecimentoCsv.escapar(" TEXTO "));
        assertEquals("", EstabelecimentoCsv.escapar(null));
    }
}
