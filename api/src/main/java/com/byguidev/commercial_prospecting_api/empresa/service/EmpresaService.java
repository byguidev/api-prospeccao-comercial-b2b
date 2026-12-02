package com.byguidev.commercial_prospecting_api.empresa.service;

import com.byguidev.commercial_prospecting_api.compartilhado.cnpj.CnpjBasico;
import com.byguidev.commercial_prospecting_api.compartilhado.exception.RecursoNaoEncontradoException;
import com.byguidev.commercial_prospecting_api.dominio.repository.NaturezaRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.QualificacaoRepository;
import com.byguidev.commercial_prospecting_api.dominio.service.DescricoesDominio;
import com.byguidev.commercial_prospecting_api.empresa.dto.EmpresaResponseDTO;
import com.byguidev.commercial_prospecting_api.empresa.model.Empresa;
import com.byguidev.commercial_prospecting_api.empresa.repository.EmpresaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class EmpresaService {
    private final EmpresaRepository repository;
    private final NaturezaRepository naturezaRepository;
    private final QualificacaoRepository qualificacaoRepository;

    // RF02: formato inválido para antes do banco (RN02.6); empresa fora da base é 404 (RN02.5)
    public EmpresaResponseDTO consultarPorCnpjBasico(String cnpjBasicoInformado) {
        CnpjBasico cnpjBasico = CnpjBasico.de(cnpjBasicoInformado);
        Empresa empresa = repository.findComSimplesByCnpjBasico(cnpjBasico.valor())
                .orElseThrow(() -> new RecursoNaoEncontradoException("cnpjBasico", "cnpj básico não encontrado na base"));
        return new EmpresaResponseDTO(empresa,
                DescricoesDominio.de(naturezaRepository, Stream.of(empresa.getNaturezaJuridica())),
                DescricoesDominio.de(qualificacaoRepository, Stream.of(empresa.getQualificacaoResponsavel())));
    }
}
