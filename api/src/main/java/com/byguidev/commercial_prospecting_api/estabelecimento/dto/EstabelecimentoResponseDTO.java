package com.byguidev.commercial_prospecting_api.estabelecimento.dto;

import com.byguidev.commercial_prospecting_api.compartilhado.constant.CodigoEnum;
import com.byguidev.commercial_prospecting_api.empresa.model.Empresa;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.Estabelecimento;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.embedded.Contato;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.embedded.Endereco;
import com.byguidev.commercial_prospecting_api.simples.model.Simples;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

public record EstabelecimentoResponseDTO(
        String cnpj,
        String identificadorMatrizFilial,
        String nomeFantasia,
        String situacaoCadastral,
        LocalDate dataSituacaoCadastral,
        String motivoSituacaoCadastral,
        String situacaoEspecial,
        LocalDate dataSituacaoEspecial,
        LocalDate dataInicioAtividade,
        String cnaeFiscalPrincipal,
        List<String> cnaeFiscalSecundaria,
        EnderecoDTO endereco,
        ContatoDTO contato,
        EmpresaDTO empresa
) {
    public record EmpresaDTO(
            String porteEmpresa,
            SimplesDTO simples,
            String razaoSocial,
            String naturezaJuridica,
            String qualificacaoResponsavel,
            Double capitalSocial,
            String enteFederativoResponsavel
    ) {
    }

    public record SimplesDTO(
            String opcaoSimples,
            LocalDate dataOpcaoSimples,
            LocalDate dataExclusaoSimples,
            String opcaoMei,
            LocalDate dataOpcaoMei,
            LocalDate dataExclusaoMei
    ) {
    }

    public record EnderecoDTO(
            String tipoLogradouro,
            String logradouro,
            String numero,
            String complemento,
            String bairro,
            String cep,
            String uf,
            String codigoMunicipio,
            String nomeMunicipio,
            String pais,
            String nomeCidadeExterior
    ) {
    }

    public record ContatoDTO(
            String ddd1,
            String telefone1,
            String ddd2,
            String telefone2,
            String dddFax,
            String fax,
            String correioEletronico
    ) {
    }

    // monta o dto a partir da entidade; enums viram o código e o id vira o cnpj formatado.
    // campo nulo no banco vira null na resposta, para uma linha incompleta não derrubar a busca inteira.
    // o nome do município vem de fora porque a entidade guarda só o código.
    public EstabelecimentoResponseDTO(Estabelecimento e, String nomeMunicipio) {
        this(
                e.getId() == null ? null : e.getId().toString(),
                codigo(e.getIdentificadorMatrizFilial()),
                e.getNomeFantasia(),
                codigo(e.getSituacaoCadastral()),
                e.getDataSituacaoCadastral(),
                e.getMotivoSituacaoCadastral(),
                e.getSituacaoEspecial(),
                e.getDataSituacaoEspecial(),
                e.getDataInicioAtividade(),
                e.getCnaeFiscalPrincipal(),
                separarCnaes(e.getCnaeFiscalSecundaria()),
                toEnderecoDTO(e.getEndereco(), nomeMunicipio),
                toContatoDTO(e.getContato()),
                toEmpresaDTO(e.getEmpresa())
        );
    }

    // porte e opções do simples viram o código; simples é nulo quando a empresa não tem registro
    private static EmpresaDTO toEmpresaDTO(Empresa emp) {
        if (emp == null) {
            return null;
        }
        return new EmpresaDTO(
                codigo(emp.getPorteEmpresa()),
                toSimplesDTO(emp.getSimples()),
                emp.getRazaoSocial(),
                emp.getNaturezaJuridica(),
                emp.getQualificacaoResponsavel(),
                emp.getCapitalSocial(),
                emp.getEnteFederativoResponsavel()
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

    private static EnderecoDTO toEnderecoDTO(Endereco end, String nomeMunicipio) {
        if (end == null) {
            return null;
        }
        return new EnderecoDTO(
                end.getTipoLogradouro(),
                end.getLogradouro(),
                end.getNumero(),
                end.getComplemento(),
                end.getBairro(),
                end.getCep(),
                end.getUf(),
                end.getMunicipio(),
                nomeMunicipio,
                end.getPais(),
                end.getNomeCidadeExterior()
        );
    }

    private static ContatoDTO toContatoDTO(Contato c) {
        if (c == null) {
            return null;
        }
        return new ContatoDTO(
                c.getDdd1(),
                c.getTelefone1(),
                c.getDdd2(),
                c.getTelefone2(),
                c.getDddFax(),
                c.getFax(),
                c.getCorreioEletronico()
        );
    }

    private static String codigo(CodigoEnum constante) {
        return constante == null ? null : constante.getCodigo();
    }

    // a coluna guarda os cnaes separados por vírgula; aqui viram uma lista
    private static List<String> separarCnaes(String cnaes) {
        if (cnaes == null || cnaes.isBlank()) {
            return List.of();
        }
        return Arrays.stream(cnaes.split(","))
                .map(String::trim)
                .filter(c -> !c.isEmpty())
                .toList();
    }
}
