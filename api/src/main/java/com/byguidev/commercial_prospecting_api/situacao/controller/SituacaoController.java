package com.byguidev.commercial_prospecting_api.situacao.controller;

import com.byguidev.commercial_prospecting_api.situacao.dto.SituacaoResponseDTO;
import com.byguidev.commercial_prospecting_api.situacao.service.SituacaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// RF09: competência carregada, datas da última carga e registros por tabela
@RestController
@RequestMapping("/situacao")
@RequiredArgsConstructor
public class SituacaoController {
    private final SituacaoService service;

    @GetMapping
    public ResponseEntity<SituacaoResponseDTO> consultar() {
        return ResponseEntity.ok(service.consultar());
    }
}
