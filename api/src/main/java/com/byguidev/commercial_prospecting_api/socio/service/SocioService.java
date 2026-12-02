package com.byguidev.commercial_prospecting_api.socio.service;

import com.byguidev.commercial_prospecting_api.compartilhado.cnpj.CnpjBasico;
import com.byguidev.commercial_prospecting_api.compartilhado.exception.RecursoNaoEncontradoException;
import com.byguidev.commercial_prospecting_api.dominio.repository.PaisRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.QualificacaoRepository;
import com.byguidev.commercial_prospecting_api.dominio.service.DescricoesDominio;
import com.byguidev.commercial_prospecting_api.empresa.repository.EmpresaRepository;
import com.byguidev.commercial_prospecting_api.socio.dto.SocioResponseDTO;
import com.byguidev.commercial_prospecting_api.socio.model.Socio;
import com.byguidev.commercial_prospecting_api.socio.repository.SocioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class SocioService {
    private final SocioRepository repository;
    private final EmpresaRepository empresaRepository;
    private final QualificacaoRepository qualificacaoRepository;
    private final PaisRepository paisRepository;

    public List<SocioResponseDTO> listarSocios(String cnpjBasicoInformado) {
        // formato inválido para aqui, antes de qualquer consulta ao banco (RN03.4)
        CnpjBasico cnpjBasico = CnpjBasico.de(cnpjBasicoInformado);

        // os sócios são da empresa (RN03.1): empresa fora da base é 404, e empresa sem sócios é lista vazia
        if (!empresaRepository.existsById(cnpjBasico.valor())) {
            throw new RecursoNaoEncontradoException("cnpjBasico", "cnpj básico não encontrado na base");
        }

        List<Socio> socios = repository.listarPorCnpjBasico(cnpjBasico.valor());
        Map<String, String> qualificacoes = DescricoesDominio.de(qualificacaoRepository, socios.stream()
                .flatMap(s -> Stream.of(s.getQualificacaoSocio(), s.getQualificacaoRepresentanteLegal())));
        Map<String, String> paises = DescricoesDominio.de(paisRepository, socios.stream().map(Socio::getPais));

        return socios.stream().map(s -> new SocioResponseDTO(s, qualificacoes, paises)).toList();
    }
}
