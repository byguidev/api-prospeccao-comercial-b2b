package com.byguidev.commercial_prospecting_api.estabelecimento.dto;

import com.byguidev.commercial_prospecting_api.dominio.dto.CodigoDescricao;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

// formato do CSV da exportação (RN05.5): separador ";", fim de linha CRLF e aspas conforme a RFC 4180. um campo com
// código e descrição vira duas colunas, e campo nulo vira célula vazia
public final class EstabelecimentoCsv {
    public static final String SEPARADOR = ";";
    public static final String FIM_DE_LINHA = "\r\n";

    private record Coluna(String nome, Function<EstabelecimentoResponseDTO, String> valor) {
    }

    private static final List<Coluna> COLUNAS = List.of(
            new Coluna("cnpj", d -> d.cnpjBasico() + d.cnpjOrdem() + d.cnpjDv()),
            new Coluna("cnpj_basico", EstabelecimentoResponseDTO::cnpjBasico),
            new Coluna("matriz_filial", d -> descricao(d.identificadorMatrizFilial())),
            new Coluna("nome_fantasia", EstabelecimentoResponseDTO::nomeFantasia),
            new Coluna("situacao_cadastral", d -> descricao(d.situacaoCadastral())),
            new Coluna("data_situacao_cadastral", d -> texto(d.dataSituacaoCadastral())),
            new Coluna("motivo_situacao_cadastral_codigo", d -> codigo(d.motivoSituacaoCadastral())),
            new Coluna("motivo_situacao_cadastral_descricao", d -> descricao(d.motivoSituacaoCadastral())),
            new Coluna("situacao_especial", EstabelecimentoResponseDTO::situacaoEspecial),
            new Coluna("data_situacao_especial", d -> texto(d.dataSituacaoEspecial())),
            new Coluna("data_inicio_atividade", d -> texto(d.dataInicioAtividade())),
            new Coluna("cnae_fiscal_principal_codigo", d -> codigo(d.cnaeFiscalPrincipal())),
            new Coluna("cnae_fiscal_principal_descricao", d -> descricao(d.cnaeFiscalPrincipal())),
            new Coluna("cnaes_secundarios", d -> d.cnaeFiscalSecundaria() == null ? null
                    : d.cnaeFiscalSecundaria().stream().map(EstabelecimentoCsv::codigo).collect(Collectors.joining(","))),
            new Coluna("tipo_logradouro", d -> d.endereco() == null ? null : d.endereco().tipoLogradouro()),
            new Coluna("logradouro", d -> d.endereco() == null ? null : d.endereco().logradouro()),
            new Coluna("numero", d -> d.endereco() == null ? null : d.endereco().numero()),
            new Coluna("complemento", d -> d.endereco() == null ? null : d.endereco().complemento()),
            new Coluna("bairro", d -> d.endereco() == null ? null : d.endereco().bairro()),
            new Coluna("cep", d -> d.endereco() == null ? null : d.endereco().cep()),
            new Coluna("uf", d -> d.endereco() == null ? null : d.endereco().uf()),
            new Coluna("municipio_codigo", d -> d.endereco() == null ? null : codigo(d.endereco().municipio())),
            new Coluna("municipio_descricao", d -> d.endereco() == null ? null : descricao(d.endereco().municipio())),
            new Coluna("pais_codigo", d -> d.endereco() == null ? null : codigo(d.endereco().pais())),
            new Coluna("pais_descricao", d -> d.endereco() == null ? null : descricao(d.endereco().pais())),
            new Coluna("nome_cidade_exterior", d -> d.endereco() == null ? null : d.endereco().nomeCidadeExterior()),
            new Coluna("ddd1", d -> d.contato() == null ? null : d.contato().ddd1()),
            new Coluna("telefone1", d -> d.contato() == null ? null : d.contato().telefone1()),
            new Coluna("ddd2", d -> d.contato() == null ? null : d.contato().ddd2()),
            new Coluna("telefone2", d -> d.contato() == null ? null : d.contato().telefone2()),
            new Coluna("ddd_fax", d -> d.contato() == null ? null : d.contato().dddFax()),
            new Coluna("fax", d -> d.contato() == null ? null : d.contato().fax()),
            new Coluna("email", d -> d.contato() == null ? null : d.contato().correioEletronico())
    );

    private EstabelecimentoCsv() {
    }

    public static String cabecalho() {
        return COLUNAS.stream().map(Coluna::nome).collect(Collectors.joining(SEPARADOR)) + FIM_DE_LINHA;
    }

    public static String linha(EstabelecimentoResponseDTO dto) {
        return COLUNAS.stream()
                .map(c -> escapar(c.valor().apply(dto)))
                .collect(Collectors.joining(SEPARADOR)) + FIM_DE_LINHA;
    }

    // campo com separador, aspa ou quebra de linha vai entre aspas, e a aspa interna é dobrada
    static String escapar(String valor) {
        if (valor == null) {
            return "";
        }
        boolean precisaDeAspas = valor.contains(SEPARADOR) || valor.contains("\"")
                || valor.contains("\r") || valor.contains("\n");
        return precisaDeAspas ? "\"" + valor.replace("\"", "\"\"") + "\"" : valor;
    }

    private static String codigo(CodigoDescricao c) {
        return c == null ? null : c.codigo();
    }

    private static String descricao(CodigoDescricao c) {
        return c == null ? null : c.descricao();
    }

    private static String texto(Object valor) {
        return valor == null ? null : valor.toString();
    }
}
