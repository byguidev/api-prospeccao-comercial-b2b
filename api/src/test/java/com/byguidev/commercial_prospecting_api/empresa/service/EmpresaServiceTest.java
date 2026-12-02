package com.byguidev.commercial_prospecting_api.empresa.service;

import com.byguidev.commercial_prospecting_api.compartilhado.exception.ParametroInvalidoException;
import com.byguidev.commercial_prospecting_api.compartilhado.exception.RecursoNaoEncontradoException;
import com.byguidev.commercial_prospecting_api.dominio.dto.CodigoDescricao;
import com.byguidev.commercial_prospecting_api.dominio.model.Natureza;
import com.byguidev.commercial_prospecting_api.dominio.model.Qualificacao;
import com.byguidev.commercial_prospecting_api.dominio.repository.NaturezaRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.QualificacaoRepository;
import com.byguidev.commercial_prospecting_api.empresa.model.Empresa;
import com.byguidev.commercial_prospecting_api.empresa.repository.EmpresaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmpresaServiceTest {
    @Mock
    EmpresaRepository repository;

    @Mock
    NaturezaRepository naturezaRepository;

    @Mock
    QualificacaoRepository qualificacaoRepository;

    @InjectMocks
    EmpresaService service;

    private static Empresa empresa(String natureza, String qualificacao) {
        var e = new Empresa();
        e.setCnpjBasico("11222333");
        e.setNaturezaJuridica(natureza);
        e.setQualificacaoResponsavel(qualificacao);
        return e;
    }

    private static Natureza natureza(String codigo, String descricao) {
        var n = new Natureza();
        n.setCodigo(codigo);
        n.setDescricao(descricao);
        return n;
    }

    private static Qualificacao qualificacao(String codigo, String descricao) {
        var q = new Qualificacao();
        q.setCodigo(codigo);
        q.setDescricao(descricao);
        return q;
    }

    @Test
    void cnpjBasicoInvalidoParaAntesDoBanco() {
        assertThrows(ParametroInvalidoException.class, () -> service.consultarPorCnpjBasico("1122233"));

        verify(repository, never()).findComSimplesByCnpjBasico(any());
        verifyNoInteractions(naturezaRepository, qualificacaoRepository);
    }

    @Test
    void cnpjBasicoForaDaBaseDevolveNaoEncontrado() {
        when(repository.findComSimplesByCnpjBasico("11222333")).thenReturn(Optional.empty());

        var e = assertThrows(RecursoNaoEncontradoException.class, () -> service.consultarPorCnpjBasico("11222333"));

        assertEquals("cnpjBasico", e.getCampo());
    }

    @Test
    void devolveCodigosComDescricao() {
        when(repository.findComSimplesByCnpjBasico("11222333")).thenReturn(Optional.of(empresa("2062", "49")));
        when(naturezaRepository.findAllById(List.of("2062"))).thenReturn(List.of(natureza("2062", "LIMITADA")));
        when(qualificacaoRepository.findAllById(List.of("49")))
                .thenReturn(List.of(qualificacao("49", "SOCIO-ADMINISTRADOR")));

        var dto = service.consultarPorCnpjBasico("11222333");

        assertEquals(new CodigoDescricao("2062", "LIMITADA"), dto.naturezaJuridica());
        assertEquals(new CodigoDescricao("49", "SOCIO-ADMINISTRADOR"), dto.qualificacaoResponsavel());
    }

    // RN02.4: sem registro no simples não é erro; sem códigos, as tabelas de domínio nem são consultadas
    @Test
    void empresaSemSimplesDevolveBlocoNulo() {
        when(repository.findComSimplesByCnpjBasico("11222333")).thenReturn(Optional.of(empresa(null, null)));

        assertNull(service.consultarPorCnpjBasico("11222333").simples());
        verifyNoInteractions(naturezaRepository, qualificacaoRepository);
    }
}
