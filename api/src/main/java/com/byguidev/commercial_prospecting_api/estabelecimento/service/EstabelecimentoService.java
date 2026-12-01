package com.byguidev.commercial_prospecting_api.estabelecimento.service;

import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoProperties;
import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoRequest;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoFiltroRequest;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoResponseDTO;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.Estabelecimento;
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

@Service
@RequiredArgsConstructor
public class EstabelecimentoService {
    // a ordem não é escolhida pelo cliente: o cnpj garante que a paginação não repita nem perca itens
    private static final Sort ORDEM_CNPJ = Sort.by("id.cnpjBasico", "id.cnpjOrdem", "id.cnpjDv");

    // o dto lê a empresa e o simples de cada estabelecimento; trazê-los na mesma consulta evita uma consulta extra por empresa
    private static final List<String> CARREGADOS_JUNTO = List.of("empresa", "empresa.simples");

    private final EstabelecimentoRepository repository;
    private final PaginacaoProperties paginacaoProperties;

    public Slice<EstabelecimentoResponseDTO> buscarEstabelecimentos(EstabelecimentoFiltroRequest filtros, PaginacaoRequest paginacao) {
        Specification<Estabelecimento> spec = EstabelecimentoSpecification.comFiltros(filtros);
        Pageable pageable = montarPageable(paginacao);
        return repository.findBy(spec, q -> q.project(CARREGADOS_JUNTO).slice(pageable)).map(EstabelecimentoResponseDTO::new);
    }

    // tamanho acima do máximo é limitado; o tamanho aplicado aparece no campo tamanho da resposta
    private Pageable montarPageable(PaginacaoRequest paginacao) {
        int page = paginacao.page() == null ? 0 : paginacao.page();
        int size = paginacao.size() == null ? paginacaoProperties.tamanhoPadrao() : paginacao.size();
        return PageRequest.of(page, Math.min(size, paginacaoProperties.tamanhoMaximo()), ORDEM_CNPJ);
    }
}
