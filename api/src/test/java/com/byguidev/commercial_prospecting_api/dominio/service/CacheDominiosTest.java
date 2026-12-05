package com.byguidev.commercial_prospecting_api.dominio.service;

import com.byguidev.commercial_prospecting_api.dominio.model.Cnae;
import com.byguidev.commercial_prospecting_api.dominio.model.Municipio;
import com.byguidev.commercial_prospecting_api.dominio.model.Pais;
import com.byguidev.commercial_prospecting_api.dominio.model.constant.TabelaDominio;
import com.byguidev.commercial_prospecting_api.dominio.repository.CnaeRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.MotivoRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.MunicipioRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.NaturezaRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.PaisRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.QualificacaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CacheDominiosTest {
    @Mock
    CnaeRepository cnaeRepository;

    @Mock
    MunicipioRepository municipioRepository;

    @Mock
    NaturezaRepository naturezaRepository;

    @Mock
    QualificacaoRepository qualificacaoRepository;

    @Mock
    PaisRepository paisRepository;

    @Mock
    MotivoRepository motivoRepository;

    RelogioAjustavel relogio = new RelogioAjustavel(Instant.parse("2026-12-02T10:00:00Z"));
    CacheDominios cache;

    @BeforeEach
    void setUp() {
        cache = new CacheDominios(cnaeRepository, municipioRepository, naturezaRepository, qualificacaoRepository,
                paisRepository, motivoRepository, new DominiosProperties(Duration.ofHours(1)), relogio);
    }

    @Test
    void dentroDoPrazoNaoVoltaAoBanco() {
        when(cnaeRepository.findAll()).thenReturn(List.of(cnae("4930201", "Transporte rodoviário de carga")));

        cache.itens(TabelaDominio.CNAES);
        relogio.avancar(Duration.ofMinutes(59));
        cache.itens(TabelaDominio.CNAES);

        verify(cnaeRepository, times(1)).findAll();
    }

    @Test
    void vencidoOPrazoReleDoBanco() {
        when(cnaeRepository.findAll()).thenReturn(List.of(cnae("4930201", "Transporte rodoviário de carga")));

        cache.itens(TabelaDominio.CNAES);
        relogio.avancar(Duration.ofHours(1));
        cache.itens(TabelaDominio.CNAES);

        verify(cnaeRepository, times(2)).findAll();
    }

    // banco sem carga ou no meio dela (RN08.5): a tabela vazia não pode ficar guardada por uma hora
    @Test
    void tabelaVaziaNaoFicaGuardada() {
        when(cnaeRepository.findAll()).thenReturn(List.of());

        cache.itens(TabelaDominio.CNAES);
        cache.itens(TabelaDominio.CNAES);

        verify(cnaeRepository, times(2)).findAll();
    }

    @Test
    void ordenaPeloValorNumericoDoCodigo() {
        when(paisRepository.findAll()).thenReturn(List.of(pais("105", "BRASIL"), pais("13", "AFEGANISTAO"), pais("8", "X")));

        List<String> codigos = cache.itens(TabelaDominio.PAISES).stream()
                .map(i -> i.codigoDescricao().codigo()).toList();

        assertEquals(List.of("8", "13", "105"), codigos);
    }

    @Test
    void cadaTabelaTemOProprioCache() {
        when(cnaeRepository.findAll()).thenReturn(List.of(cnae("4930201", "Transporte")));
        when(municipioRepository.findAll()).thenReturn(List.of(municipio("7107", "SAO PAULO")));

        assertEquals("4930201", cache.itens(TabelaDominio.CNAES).getFirst().codigoDescricao().codigo());
        assertEquals("7107", cache.itens(TabelaDominio.MUNICIPIOS).getFirst().codigoDescricao().codigo());
    }

    @Test
    void descricoesDevolveOMapaCodigoParaDescricaoSemItensSemDescricao() {
        when(cnaeRepository.findAll()).thenReturn(List.of(cnae("4930201", "Transporte"), cnae("4930202", null)));

        assertEquals(Map.of("4930201", "Transporte"), cache.descricoes(TabelaDominio.CNAES));
    }

    @Test
    void descricoesReaproveitaOCache() {
        when(cnaeRepository.findAll()).thenReturn(List.of(cnae("4930201", "Transporte")));

        cache.descricoes(TabelaDominio.CNAES);
        cache.descricoes(TabelaDominio.CNAES);

        verify(cnaeRepository, times(1)).findAll();
    }

    private static Cnae cnae(String codigo, String descricao) {
        Cnae c = new Cnae();
        c.setCodigo(codigo);
        c.setDescricao(descricao);
        return c;
    }

    private static Municipio municipio(String codigo, String descricao) {
        Municipio m = new Municipio();
        m.setCodigo(codigo);
        m.setDescricao(descricao);
        return m;
    }

    private static Pais pais(String codigo, String descricao) {
        Pais p = new Pais();
        p.setCodigo(codigo);
        p.setDescricao(descricao);
        return p;
    }

    static final class RelogioAjustavel extends Clock {
        private Instant agora;

        RelogioAjustavel(Instant agora) {
            this.agora = agora;
        }

        void avancar(Duration tempo) {
            agora = agora.plus(tempo);
        }

        @Override
        public Instant instant() {
            return agora;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
