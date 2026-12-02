package com.byguidev.commercial_prospecting_api.empresa.controller;

import com.byguidev.commercial_prospecting_api.empresa.dto.EmpresaResponseDTO;
import com.byguidev.commercial_prospecting_api.empresa.service.EmpresaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// a empresa é identificada pelo cnpj básico (RN02.5). a validação fica no service, para formato errado ser 400 e não 404
@RestController
@RequestMapping("/empresas")
@RequiredArgsConstructor
public class EmpresaController {
    private final EmpresaService service;

    // RF02: dados da empresa e do simples
    @GetMapping("/{cnpjBasico}")
    public ResponseEntity<EmpresaResponseDTO> consultarPorCnpjBasico(@PathVariable String cnpjBasico) {
        return ResponseEntity.ok(service.consultarPorCnpjBasico(cnpjBasico));
    }
}
