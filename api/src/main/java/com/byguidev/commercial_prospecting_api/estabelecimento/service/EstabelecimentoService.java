package com.byguidev.commercial_prospecting_api.estabelecimento.service;

import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoProperties;
import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoRequest;
import com.byguidev.commercial_prospecting_api.dominio.model.Dominio;
import com.byguidev.commercial_prospecting_api.dominio.repository.CnaeRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.DominioRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.MotivoRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.MunicipioRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.NaturezaRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.PaisRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.QualificacaoRepository;
import com.byguidev.commercial_prospecting_api.empresa.model.Empresa;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.Descricoes;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoFiltroRequest;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoResponseDTO;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.Estabelecimento;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.embedded.Endereco;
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
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class EstabelecimentoService {
    // a ordem não é escolhida pelo cliente: o cnpj garante que a paginação não repita nem perca itens
    private static final Sort ORDEM_CNPJ = Sort.by("id.cnpjBasico", "id.cnpjOrdem", "id.cnpjDv");

    // o dto lê a empresa e o simples de cada estabelecimento; trazê-los na mesma consulta evita uma consulta extra por empresa
    private static final List<String> CARREGADOS_JUNTO = List.of("empresa", "empresa.simples");

    private final EstabelecimentoRepository repository;
    private final CnaeRepository cnaeRepository;
    private final MotivoRepository motivoRepository;
    private final MunicipioRepository municipioRepository;
    private final NaturezaRepository naturezaRepository;
    private final PaisRepository paisRepository;
    private final QualificacaoRepository qualificacaoRepository;
    private final PaginacaoProperties paginacaoProperties;

    public Slice<EstabelecimentoResponseDTO> buscarEstabelecimentos(EstabelecimentoFiltroRequest filtros, PaginacaoRequest paginacao) {
        Specification<Estabelecimento> spec = EstabelecimentoSpecification.comFiltros(filtros);
        Pageable pageable = montarPageable(paginacao);
        Slice<Estabelecimento> fatia = repository.findBy(spec, q -> q.project(CARREGADOS_JUNTO).slice(pageable));
        Descricoes descricoes = buscarDescricoes(fatia.getContent());
        return fatia.map(e -> new EstabelecimentoResponseDTO(e, descricoes));
    }

    // os códigos no estabelecimento e na empresa são referências lógicas, sem relacionamento JPA com as tabelas de domínio
    private Descricoes buscarDescricoes(List<Estabelecimento> pagina) {
        List<Empresa> empresas = pagina.stream().map(Estabelecimento::getEmpresa).filter(Objects::nonNull).toList();
        List<Endereco> enderecos = pagina.stream().map(Estabelecimento::getEndereco).filter(Objects::nonNull).toList();
        return new Descricoes(
                descricoes(cnaeRepository, pagina.stream().flatMap(e ->
                        Stream.concat(Stream.ofNullable(e.getCnaeFiscalPrincipal()), e.cnaesSecundarios().stream()))),
                descricoes(motivoRepository, pagina.stream().map(Estabelecimento::getMotivoSituacaoCadastral)),
                descricoes(municipioRepository, enderecos.stream().map(Endereco::getMunicipio)),
                descricoes(naturezaRepository, empresas.stream().map(Empresa::getNaturezaJuridica)),
                descricoes(paisRepository, enderecos.stream().map(Endereco::getPais)),
                descricoes(qualificacaoRepository, empresas.stream().map(Empresa::getQualificacaoResponsavel))
        );
    }

    // uma consulta por tabela, só com os códigos da página; tabela sem nenhum código na página não é consultada
    private static Map<String, String> descricoes(DominioRepository<?> repository, Stream<String> codigos) {
        List<String> distintos = codigos.filter(c -> c != null && !c.isBlank()).distinct().toList();
        if (distintos.isEmpty()) {
            return Map.of();
        }
        return repository.findAllById(distintos).stream()
                .filter(d -> d.getDescricao() != null)
                .collect(Collectors.toMap(Dominio::getCodigo, Dominio::getDescricao, (a, b) -> a));
    }

    // tamanho acima do máximo é limitado; o tamanho aplicado aparece no campo tamanho da resposta
    private Pageable montarPageable(PaginacaoRequest paginacao) {
        int page = paginacao.page() == null ? 0 : paginacao.page();
        int size = paginacao.size() == null ? paginacaoProperties.tamanhoPadrao() : paginacao.size();
        return PageRequest.of(page, Math.min(size, paginacaoProperties.tamanhoMaximo()), ORDEM_CNPJ);
    }
}
