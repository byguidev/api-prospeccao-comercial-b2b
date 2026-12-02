package com.byguidev.commercial_prospecting_api.socio.service;

import com.byguidev.commercial_prospecting_api.compartilhado.exception.ParametroInvalidoException;
import com.byguidev.commercial_prospecting_api.compartilhado.exception.RecursoNaoEncontradoException;
import com.byguidev.commercial_prospecting_api.dominio.model.Pais;
import com.byguidev.commercial_prospecting_api.dominio.model.Qualificacao;
import com.byguidev.commercial_prospecting_api.dominio.repository.PaisRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.QualificacaoRepository;
import com.byguidev.commercial_prospecting_api.empresa.repository.EmpresaRepository;
import com.byguidev.commercial_prospecting_api.socio.dto.SocioResponseDTO;
import com.byguidev.commercial_prospecting_api.socio.model.Socio;
import com.byguidev.commercial_prospecting_api.socio.repository.SocioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SocioServiceTest {
    @Mock
    SocioRepository repository;

    @Mock
    EmpresaRepository empresaRepository;

    @Mock
    QualificacaoRepository qualificacaoRepository;

    @Mock
    PaisRepository paisRepository;

    SocioService service;

    @BeforeEach
    void setUp() {
        service = new SocioService(repository, empresaRepository, qualificacaoRepository, paisRepository);
    }

    private static Socio socio(String nome, String qualificacao, String pais, String qualificacaoRepresentante) {
        Socio s = new Socio();
        s.setNomeSocioRazaoSocial(nome);
        s.setQualificacaoSocio(qualificacao);
        s.setPais(pais);
        s.setNomeRepresentante(qualificacaoRepresentante == null ? null : "REPRESENTANTE");
        s.setQualificacaoRepresentanteLegal(qualificacaoRepresentante);
        return s;
    }

    private static Qualificacao qualificacao(String codigo, String descricao) {
        Qualificacao q = new Qualificacao();
        q.setCodigo(codigo);
        q.setDescricao(descricao);
        return q;
    }

    private static Pais pais(String codigo, String descricao) {
        Pais p = new Pais();
        p.setCodigo(codigo);
        p.setDescricao(descricao);
        return p;
    }

    @Test
    void cnpjBasicoInvalidoParaAntesDeQualquerConsulta() {
        assertThrows(ParametroInvalidoException.class, () -> service.listarSocios("1122233"));

        verifyNoInteractions(repository, empresaRepository, qualificacaoRepository, paisRepository);
    }

    @Test
    void cnpjBasicoForaDaBaseDevolveNaoEncontradoSemBuscarSocios() {
        when(empresaRepository.existsById("11222333")).thenReturn(false);

        var e = assertThrows(RecursoNaoEncontradoException.class, () -> service.listarSocios("11222333"));

        assertEquals("cnpjBasico", e.getCampo());
        verify(repository, never()).listarPorCnpjBasico(any());
    }

    @Test
    void qualificacoesDoSocioEDoRepresentanteVaoNumaSoConsulta() {
        when(empresaRepository.existsById("11222333")).thenReturn(true);
        when(repository.listarPorCnpjBasico("11222333")).thenReturn(List.of(socio("FULANO", "49", "105", "05")));
        when(qualificacaoRepository.findAllById(List.of("49", "05")))
                .thenReturn(List.of(qualificacao("49", "Sócio-Administrador"), qualificacao("05", "Administrador")));
        when(paisRepository.findAllById(List.of("105"))).thenReturn(List.of(pais("105", "BRASIL")));

        SocioResponseDTO dto = service.listarSocios("11222333").get(0);

        assertEquals("Sócio-Administrador", dto.qualificacaoSocio().descricao());
        assertEquals("BRASIL", dto.pais().descricao());
        assertEquals("Administrador", dto.representanteLegal().qualificacao().descricao());
    }

    @Test
    void empresaSemSociosDevolveListaVaziaSemConsultarTabelasDeDominio() {
        when(empresaRepository.existsById("11222333")).thenReturn(true);
        when(repository.listarPorCnpjBasico("11222333")).thenReturn(List.of());

        assertTrue(service.listarSocios("11222333").isEmpty());

        verifyNoInteractions(qualificacaoRepository, paisRepository);
    }
}
