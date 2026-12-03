package com.byguidev.commercial_prospecting_api.dominio.controller;

import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.FatiaResponse;
import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoRequest;
import com.byguidev.commercial_prospecting_api.dominio.dto.CodigoDescricao;
import com.byguidev.commercial_prospecting_api.dominio.dto.DominioFiltroRequest;
import com.byguidev.commercial_prospecting_api.dominio.service.DominioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// RF04: pares código e descrição para montar os campos de seleção dos filtros do RF01
@RestController
@RequestMapping("/dominios")
@RequiredArgsConstructor
public class DominioController {
    private final DominioService service;

    // ex.: /dominios/cnaes?busca=transporte&page=0&size=20. a tabela é conferida no service, para o erro sair no
    // formato dos demais (como o cnpj no RF02)
    @GetMapping("/{tabela}")
    public ResponseEntity<FatiaResponse<CodigoDescricao>> listar(
            @PathVariable String tabela,
            @Valid @ModelAttribute DominioFiltroRequest filtro,
            @Valid @ModelAttribute PaginacaoRequest paginacao) {
        return ResponseEntity.ok(FatiaResponse.de(service.listar(tabela, filtro, paginacao)));
    }
}
