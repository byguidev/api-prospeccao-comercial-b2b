package com.byguidev.commercial_prospecting_api.socio.controller;

import com.byguidev.commercial_prospecting_api.socio.dto.SocioResponseDTO;
import com.byguidev.commercial_prospecting_api.socio.service.SocioService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// os sócios são um sub-recurso da empresa (RN03.1). o controller fica no pacote socio para as dependências
// seguirem num sentido só (socio -> empresa)
@RestController
@RequestMapping("/empresas/{cnpjBasico}/socios")
@RequiredArgsConstructor
public class SocioController {
    private final SocioService service;

    // o cnpj básico vai no caminho, sem máscara (RN02.6); a validação fica no service
    @GetMapping
    public ResponseEntity<List<SocioResponseDTO>> listarSocios(@PathVariable String cnpjBasico) {
        return ResponseEntity.ok(service.listarSocios(cnpjBasico));
    }
}
