package com.byguidev.commercial_prospecting_api.estabelecimento.controller;

import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.FatiaResponse;
import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoRequest;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoFiltroRequest;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoResponseDTO;
import com.byguidev.commercial_prospecting_api.estabelecimento.service.EstabelecimentoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/estabelecimentos")
@RequiredArgsConstructor
public class EstabelecimentoController {
    private final EstabelecimentoService service;

    @GetMapping
    public ResponseEntity<FatiaResponse<EstabelecimentoResponseDTO>> buscarEstabelecimentos(
            @Valid @ModelAttribute EstabelecimentoFiltroRequest filtros,
            @Valid @ModelAttribute PaginacaoRequest paginacao) {
        FatiaResponse<EstabelecimentoResponseDTO> estabelecimentos = FatiaResponse.de(service.buscarEstabelecimentos(filtros, paginacao));
        return ResponseEntity.ok().body(estabelecimentos);
    }

    // RF02: dados do estabelecimento; a empresa fica em /empresas/{cnpjBasico} (RN02.5).
    // o cnpj vai no caminho, sem máscara (RN02.1); a validação fica no service, para formato errado ser 400 e não 404
    @GetMapping("/{cnpj}")
    public ResponseEntity<EstabelecimentoResponseDTO> consultarPorCnpj(@PathVariable String cnpj) {
        return ResponseEntity.ok(service.consultarPorCnpj(cnpj));
    }
}
