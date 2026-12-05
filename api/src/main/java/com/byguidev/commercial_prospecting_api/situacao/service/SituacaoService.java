package com.byguidev.commercial_prospecting_api.situacao.service;

import com.byguidev.commercial_prospecting_api.situacao.dto.SituacaoResponseDTO;
import com.byguidev.commercial_prospecting_api.situacao.repository.EstadoCargaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SituacaoService {
    private final EstadoCargaRepository repository;

    // base sem carga não é erro (RN09.2): a resposta diz que não há dados
    public SituacaoResponseDTO consultar() {
        return repository.buscar().map(SituacaoResponseDTO::de).orElseGet(SituacaoResponseDTO::semCarga);
    }
}
