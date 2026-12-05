package com.byguidev.commercial_prospecting_api.situacao.service;

import com.byguidev.commercial_prospecting_api.situacao.dto.SituacaoResponseDTO;
import com.byguidev.commercial_prospecting_api.situacao.model.constant.SituacaoCarga;
import com.byguidev.commercial_prospecting_api.situacao.repository.EstadoCargaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class SituacaoService {
    private final EstadoCargaRepository repository;

    // base sem carga não é erro (RN09.2): a resposta diz que não há dados. os índices ausentes só são conferidos com a
    // carga concluída (RN09.4)
    public SituacaoResponseDTO consultar() {
        return repository.buscar()
                .map(estado -> estado.concluida()
                        ? SituacaoResponseDTO.de(estado, repository.indicesAusentes())
                        : SituacaoResponseDTO.de(estado))
                .orElseGet(SituacaoResponseDTO::semCarga);
    }

    // ao subir, avisa no log se falta algum índice de busca (RN09.4). um índice que está no indices.sql e não no banco
    // deixa buscas lentas sem nenhum erro visível. falhar aqui (banco fora do ar, por exemplo) não impede a API de subir
    @EventListener(ApplicationReadyEvent.class)
    public void avisarIndicesAusentes() {
        try {
            SituacaoResponseDTO situacao = consultar();
            if (situacao.situacao() == SituacaoCarga.CONCLUIDA && !situacao.indicesAusentes().isEmpty()) {
                log.warn("Índices de busca ausentes no banco: {}. Rode o data/scripts/carregar_banco.py para aplicar o indices.sql.",
                        String.join(", ", situacao.indicesAusentes()));
            }
        } catch (RuntimeException e) {
            log.warn("Não foi possível conferir os índices de busca ao subir: {}", e.getMessage());
        }
    }
}
