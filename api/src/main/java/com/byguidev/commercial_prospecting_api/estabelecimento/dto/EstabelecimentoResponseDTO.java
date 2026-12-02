package com.byguidev.commercial_prospecting_api.estabelecimento.dto;

import com.byguidev.commercial_prospecting_api.dominio.dto.CodigoDescricao;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.Estabelecimento;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.embedded.Contato;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.embedded.Endereco;

import java.time.LocalDate;
import java.util.List;

public record EstabelecimentoResponseDTO(
        String cnpjBasico,
        String cnpjOrdem,
        String cnpjDv,
        CodigoDescricao identificadorMatrizFilial,
        String nomeFantasia,
        CodigoDescricao situacaoCadastral,
        LocalDate dataSituacaoCadastral,
        CodigoDescricao motivoSituacaoCadastral,
        String situacaoEspecial,
        LocalDate dataSituacaoEspecial,
        LocalDate dataInicioAtividade,
        CodigoDescricao cnaeFiscalPrincipal,
        List<CodigoDescricao> cnaeFiscalSecundaria,
        EnderecoDTO endereco,
        ContatoDTO contato
) {
    public record EnderecoDTO(
            String tipoLogradouro,
            String logradouro,
            String numero,
            String complemento,
            String bairro,
            String cep,
            String uf,
            CodigoDescricao municipio,
            CodigoDescricao pais,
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

    // monta o dto a partir da entidade; o id sai em três campos, sem máscara (juntar e mascarar fica a cargo do
    // cliente). o cnpj básico leva à empresa (RN02.5).
    // a empresa não vem junto: ela tem rota própria.
    // campo nulo no banco vira null na resposta, para uma linha incompleta não derrubar a busca inteira.
    // códigos de tabelas de domínio saem com a descrição, que vem de fora porque a entidade guarda só o código.
    public EstabelecimentoResponseDTO(Estabelecimento e, Descricoes d) {
        this(
                e.getId() == null ? null : e.getId().getCnpjBasico(),
                e.getId() == null ? null : e.getId().getCnpjOrdem(),
                e.getId() == null ? null : e.getId().getCnpjDv(),
                CodigoDescricao.de(e.getIdentificadorMatrizFilial()),
                e.getNomeFantasia(),
                CodigoDescricao.de(e.getSituacaoCadastral()),
                e.getDataSituacaoCadastral(),
                CodigoDescricao.de(e.getMotivoSituacaoCadastral(), d.motivos()),
                e.getSituacaoEspecial(),
                e.getDataSituacaoEspecial(),
                e.getDataInicioAtividade(),
                CodigoDescricao.de(e.getCnaeFiscalPrincipal(), d.cnaes()),
                e.cnaesSecundarios().stream().map(c -> CodigoDescricao.de(c, d.cnaes())).toList(),
                toEnderecoDTO(e.getEndereco(), d),
                toContatoDTO(e.getContato())
        );
    }

    private static EnderecoDTO toEnderecoDTO(Endereco end, Descricoes d) {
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
                CodigoDescricao.de(end.getMunicipio(), d.municipios()),
                CodigoDescricao.de(end.getPais(), d.paises()),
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
}
