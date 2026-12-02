package com.byguidev.commercial_prospecting_api.estabelecimento.service;

import com.byguidev.commercial_prospecting_api.compartilhado.cnpj.Cnpj;
import com.byguidev.commercial_prospecting_api.compartilhado.exception.RecursoNaoEncontradoException;
import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoProperties;
import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoRequest;
import com.byguidev.commercial_prospecting_api.dominio.repository.CnaeRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.MotivoRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.MunicipioRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.PaisRepository;
import com.byguidev.commercial_prospecting_api.dominio.service.DescricoesDominio;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.Descricoes;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoFiltroRequest;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoResponseDTO;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.Estabelecimento;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.embedded.Endereco;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.embedded.EstabelecimentoId;
import com.byguidev.commercial_prospecting_api.estabelecimento.repository.EstabelecimentoRepository;
import com.byguidev.commercial_prospecting_api.estabelecimento.specification.EstabelecimentoSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class EstabelecimentoService {
    // a ordem não é escolhida pelo cliente: o cnpj garante que a paginação não repita nem perca itens
    private static final Sort ORDEM_CNPJ = Sort.by("id.cnpjBasico", "id.cnpjOrdem", "id.cnpjDv");

    private final EstabelecimentoRepository repository;
    private final CnaeRepository cnaeRepository;
    private final MotivoRepository motivoRepository;
    private final MunicipioRepository municipioRepository;
    private final PaisRepository paisRepository;
    private final PaginacaoProperties paginacaoProperties;

    // a resposta não traz a empresa, então ela não é carregada; os filtros sobre ela ainda fazem o join no where
    public Slice<EstabelecimentoResponseDTO> buscarEstabelecimentos(EstabelecimentoFiltroRequest filtros, PaginacaoRequest paginacao) {
        Specification<Estabelecimento> spec = EstabelecimentoSpecification.comFiltros(filtros);
        Pageable pageable = montarPageable(paginacao);
        Slice<Estabelecimento> fatia = repository.findBy(spec, q -> q.slice(pageable));
        Descricoes descricoes = buscarDescricoes(fatia.getContent());
        return fatia.map(e -> new EstabelecimentoResponseDTO(e, descricoes));
    }

    // RF02: cnpj inválido ou com máscara para antes do banco (RN02.1 e RN02.2); cnpj completo fora da base é 404 (RN02.5).
    // a resposta é a mesma de um item da busca, com os códigos acompanhados da descrição (RN02.3)
    public EstabelecimentoResponseDTO consultarPorCnpj(String cnpjInformado) {
        Cnpj cnpj = Cnpj.de(cnpjInformado);
        Estabelecimento estabelecimento = repository.findById(new EstabelecimentoId(cnpj.basico(), cnpj.ordem(), cnpj.dv()))
                .orElseThrow(() -> new RecursoNaoEncontradoException("cnpj", "cnpj não encontrado na base"));
        return new EstabelecimentoResponseDTO(estabelecimento, buscarDescricoes(List.of(estabelecimento)));
    }

    // os códigos no estabelecimento são referências lógicas, sem relacionamento JPA com as tabelas de domínio
    private Descricoes buscarDescricoes(List<Estabelecimento> estabelecimentos) {
        List<Endereco> enderecos = estabelecimentos.stream().map(Estabelecimento::getEndereco).filter(Objects::nonNull).toList();
        return new Descricoes(
                DescricoesDominio.de(cnaeRepository, estabelecimentos.stream().flatMap(e ->
                        Stream.concat(Stream.ofNullable(e.getCnaeFiscalPrincipal()), e.cnaesSecundarios().stream()))),
                DescricoesDominio.de(motivoRepository, estabelecimentos.stream().map(Estabelecimento::getMotivoSituacaoCadastral)),
                DescricoesDominio.de(municipioRepository, enderecos.stream().map(Endereco::getMunicipio)),
                DescricoesDominio.de(paisRepository, enderecos.stream().map(Endereco::getPais))
        );
    }

    // tamanho acima do máximo é limitado; o tamanho aplicado aparece no campo tamanho da resposta
    private Pageable montarPageable(PaginacaoRequest paginacao) {
        int page = paginacao.page() == null ? 0 : paginacao.page();
        int size = paginacao.size() == null ? paginacaoProperties.tamanhoPadrao() : paginacao.size();
        return PageRequest.of(page, Math.min(size, paginacaoProperties.tamanhoMaximo()), ORDEM_CNPJ);
    }
}
