package com.byguidev.commercial_prospecting_api.estabelecimento.service;

import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoProperties;
import com.byguidev.commercial_prospecting_api.dominio.model.Municipio;
import com.byguidev.commercial_prospecting_api.dominio.repository.MunicipioRepository;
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
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EstabelecimentoService {
    // a ordem não é escolhida pelo cliente: o cnpj garante que a paginação não repita nem perca itens
    private static final Sort ORDEM_CNPJ = Sort.by("id.cnpjBasico", "id.cnpjOrdem", "id.cnpjDv");

    // o dto lê a empresa e o simples de cada estabelecimento; trazê-los na mesma consulta evita uma consulta extra por empresa
    private static final List<String> CARREGADOS_JUNTO = List.of("empresa", "empresa.simples");

    private final EstabelecimentoRepository repository;
    private final MunicipioRepository municipioRepository;
    private final PaginacaoProperties paginacaoProperties;

    public Slice<EstabelecimentoResponseDTO> buscarEstabelecimentos(EstabelecimentoFiltroRequest filtros, PaginacaoRequest paginacao) {
        Specification<Estabelecimento> spec = EstabelecimentoSpecification.comFiltros(filtros);
        Pageable pageable = montarPageable(paginacao);
        Slice<Estabelecimento> fatia = repository.findBy(spec, q -> q.project(CARREGADOS_JUNTO).slice(pageable));
        Map<String, String> nomesDosMunicipios = buscarNomesDosMunicipios(fatia.getContent());
        return fatia.map(e -> new EstabelecimentoResponseDTO(e, nomeDoMunicipio(nomesDosMunicipios, e)));
    }

    // uma consulta só para os municípios da página; o código no estabelecimento é uma referência lógica, sem relacionamento JPA
    private Map<String, String> buscarNomesDosMunicipios(List<Estabelecimento> estabelecimentos) {
        List<String> codigos = estabelecimentos.stream()
                .map(EstabelecimentoService::codigoDoMunicipio)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (codigos.isEmpty()) {
            return Map.of();
        }
        return municipioRepository.findAllById(codigos).stream()
                .filter(m -> m.getDescricao() != null)
                .collect(Collectors.toMap(Municipio::getCodigo, Municipio::getDescricao, (a, b) -> a));
    }

    // Map.of().get(null) lança exceção, então estabelecimento sem município (ex.: exterior) não pode ir direto ao get
    private static String nomeDoMunicipio(Map<String, String> nomes, Estabelecimento e) {
        String codigo = codigoDoMunicipio(e);
        return codigo == null ? null : nomes.get(codigo);
    }

    private static String codigoDoMunicipio(Estabelecimento e) {
        return e.getEndereco() == null ? null : e.getEndereco().getMunicipio();
    }

    // tamanho acima do máximo é limitado; o tamanho aplicado aparece no campo tamanho da resposta
    private Pageable montarPageable(PaginacaoRequest paginacao) {
        int page = paginacao.page() == null ? 0 : paginacao.page();
        int size = paginacao.size() == null ? paginacaoProperties.tamanhoPadrao() : paginacao.size();
        return PageRequest.of(page, Math.min(size, paginacaoProperties.tamanhoMaximo()), ORDEM_CNPJ);
    }
}
