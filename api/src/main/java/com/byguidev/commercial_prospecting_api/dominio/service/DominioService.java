package com.byguidev.commercial_prospecting_api.dominio.service;

import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoProperties;
import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoRequest;
import com.byguidev.commercial_prospecting_api.dominio.dto.CodigoDescricao;
import com.byguidev.commercial_prospecting_api.dominio.dto.DominioFiltroRequest;
import com.byguidev.commercial_prospecting_api.dominio.model.constant.TabelaDominio;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DominioService {
    private final CacheDominios cache;
    private final PaginacaoProperties paginacaoProperties;

    // RF04: a tabela vem inteira do cache (RN04.3), já ordenada pelo código; a busca e a página são feitas em memória.
    // tabela inexistente para antes do cache, como 404
    public Slice<CodigoDescricao> listar(String tabela, DominioFiltroRequest filtro, PaginacaoRequest paginacao) {
        List<ItemDominio> itens = cache.itens(TabelaDominio.doCaminho(tabela));
        Pageable pageable = paginacao.paraPageable(paginacaoProperties, Sort.unsorted());
        String termo = TextoBusca.normalizar(filtro.busca());

        // como o slice do spring data: pede um item a mais só para saber se existe próxima página
        List<CodigoDescricao> pedaco = itens.stream()
                .filter(i -> termo.isEmpty() || i.contem(termo))
                .skip(pageable.getOffset())
                .limit(pageable.getPageSize() + 1L)
                .map(ItemDominio::codigoDescricao)
                .toList();
        boolean temProxima = pedaco.size() > pageable.getPageSize();
        return new SliceImpl<>(temProxima ? pedaco.subList(0, pageable.getPageSize()) : pedaco, pageable, temProxima);
    }
}
