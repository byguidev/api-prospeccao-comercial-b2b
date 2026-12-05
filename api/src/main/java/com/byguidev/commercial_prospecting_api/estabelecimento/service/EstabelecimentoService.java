package com.byguidev.commercial_prospecting_api.estabelecimento.service;

import com.byguidev.commercial_prospecting_api.compartilhado.cnpj.Cnpj;
import com.byguidev.commercial_prospecting_api.compartilhado.exception.LimiteExportacaoExcedidoException;
import com.byguidev.commercial_prospecting_api.compartilhado.exception.RecursoNaoEncontradoException;
import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoProperties;
import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoRequest;
import com.byguidev.commercial_prospecting_api.dominio.model.constant.TabelaDominio;
import com.byguidev.commercial_prospecting_api.dominio.repository.CnaeRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.MotivoRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.MunicipioRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.PaisRepository;
import com.byguidev.commercial_prospecting_api.dominio.service.CacheDominios;
import com.byguidev.commercial_prospecting_api.dominio.service.DescricoesDominio;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.Descricoes;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoCsv;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoFiltroRequest;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoResponseDTO;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.Estabelecimento;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.embedded.Endereco;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.embedded.EstabelecimentoId;
import com.byguidev.commercial_prospecting_api.estabelecimento.repository.EstabelecimentoRepository;
import com.byguidev.commercial_prospecting_api.estabelecimento.specification.EstabelecimentoSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class EstabelecimentoService {
    // a ordem não é escolhida pelo cliente: o cnpj garante que a paginação não repita nem perca itens
    private static final Sort ORDEM_CNPJ = Sort.by("id.cnpjBasico", "id.cnpjOrdem", "id.cnpjDv");
    // estabelecimentos lidos do cursor por vez na exportação
    private static final int TAMANHO_LOTE_EXPORTACAO = 1000;
    // o Excel só reconhece UTF-8 num arquivo que começa com a marca de ordem de bytes (RN05.5)
    private static final String BOM = "﻿";

    private final EstabelecimentoRepository repository;
    private final CnaeRepository cnaeRepository;
    private final MotivoRepository motivoRepository;
    private final MunicipioRepository municipioRepository;
    private final PaisRepository paisRepository;
    private final PaginacaoProperties paginacaoProperties;
    private final ExportacaoProperties exportacaoProperties;
    private final CacheDominios cacheDominios;

    // a resposta não traz a empresa, então ela não é carregada; os filtros sobre ela ainda fazem o join no where
    public Slice<EstabelecimentoResponseDTO> buscarEstabelecimentos(EstabelecimentoFiltroRequest filtros, PaginacaoRequest paginacao) {
        Specification<Estabelecimento> spec = EstabelecimentoSpecification.comFiltros(filtros);
        Pageable pageable = paginacao.paraPageable(paginacaoProperties, ORDEM_CNPJ);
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

    // RF05: confere o limite antes de gerar qualquer byte (RN05.3). só lê as chaves, até limite + 1, sem contar o total
    public void verificarLimiteExportacao(EstabelecimentoFiltroRequest filtros) {
        int limite = exportacaoProperties.limite();
        if (repository.excedeLimite(EstabelecimentoSpecification.comFiltros(filtros), limite)) {
            throw new LimiteExportacaoExcedidoException(limite);
        }
    }

    // RF05: escreve o CSV na saída, aos poucos (RN05.4). mesmos filtros, ordem e campos da busca do RF01 (RN05.1).
    // a transação é necessária para o cursor do banco; as descrições vêm do cache, sem consultar o banco no meio do cursor
    @Transactional(readOnly = true)
    public void exportarCsv(EstabelecimentoFiltroRequest filtros, OutputStream saida) throws IOException {
        Specification<Estabelecimento> spec = EstabelecimentoSpecification.comFiltros(filtros);
        Descricoes descricoes = new Descricoes(
                cacheDominios.descricoes(TabelaDominio.CNAES),
                cacheDominios.descricoes(TabelaDominio.MOTIVOS),
                cacheDominios.descricoes(TabelaDominio.MUNICIPIOS),
                cacheDominios.descricoes(TabelaDominio.PAISES));
        Writer escritor = new OutputStreamWriter(saida, StandardCharsets.UTF_8);
        try {
            escritor.write(BOM);
            escritor.write(EstabelecimentoCsv.cabecalho());
            repository.paraCadaLote(spec, ORDEM_CNPJ, TAMANHO_LOTE_EXPORTACAO, lote -> {
                try {
                    for (Estabelecimento e : lote) {
                        escritor.write(EstabelecimentoCsv.linha(new EstabelecimentoResponseDTO(e, descricoes)));
                    }
                    escritor.flush();
                } catch (IOException ex) {
                    throw new UncheckedIOException(ex);
                }
            });
            escritor.flush();
        } catch (UncheckedIOException ex) {
            throw ex.getCause();
        }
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
}
