package com.byguidev.commercial_prospecting_api.socio.dto;

import com.byguidev.commercial_prospecting_api.socio.model.Socio;
import com.byguidev.commercial_prospecting_api.socio.model.constant.FaixaEtaria;
import com.byguidev.commercial_prospecting_api.socio.model.constant.TipoSocio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SocioResponseDTOTest {
    private static final Map<String, String> QUALIFICACOES = Map.of("49", "Sócio-Administrador", "05", "Administrador");
    private static final Map<String, String> PAISES = Map.of("105", "BRASIL");

    private static Socio socioPessoaFisica() {
        Socio s = new Socio();
        s.setIdentificadorSocio(TipoSocio.PESSOA_FISICA);
        s.setNomeSocioRazaoSocial("FULANO DE TAL");
        s.setCpfCnpjSocio("***123456**");
        s.setQualificacaoSocio("49");
        s.setDataEntradaSociedade(LocalDate.of(2015, 3, 10));
        s.setFaixaEtaria(FaixaEtaria.DE_41_A_50_ANOS);
        return s;
    }

    @Test
    void codigosSaemComDescricao() {
        var dto = new SocioResponseDTO(socioPessoaFisica(), QUALIFICACOES, PAISES);

        assertEquals("2", dto.identificadorSocio().codigo());
        assertEquals("Pessoa física", dto.identificadorSocio().descricao());
        assertEquals("49", dto.qualificacaoSocio().codigo());
        assertEquals("Sócio-Administrador", dto.qualificacaoSocio().descricao());
        assertEquals("5", dto.faixaEtaria().codigo());
        assertEquals("41 a 50 anos", dto.faixaEtaria().descricao());
        assertEquals(LocalDate.of(2015, 3, 10), dto.dataEntradaSociedade());
    }

    // RN03.3: o cpf já vem mascarado da receita e sai como veio
    @Test
    void cpfMascaradoSaiComoVeio() {
        var dto = new SocioResponseDTO(socioPessoaFisica(), QUALIFICACOES, PAISES);

        assertEquals("***123456**", dto.cpfCnpjSocio());
    }

    @Test
    void qualificacaoForaDaTabelaMantemOCodigoComDescricaoNula() {
        Socio s = socioPessoaFisica();
        s.setQualificacaoSocio("99");

        var dto = new SocioResponseDTO(s, QUALIFICACOES, PAISES);

        assertEquals("99", dto.qualificacaoSocio().codigo());
        assertNull(dto.qualificacaoSocio().descricao());
    }

    @Test
    void camposSemCodigoSaemNulos() {
        var dto = new SocioResponseDTO(new Socio(), QUALIFICACOES, PAISES);

        assertNull(dto.identificadorSocio());
        assertNull(dto.qualificacaoSocio());
        assertNull(dto.faixaEtaria());
        assertNull(dto.pais());
        assertNull(dto.representanteLegal());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void semNomeDeRepresentanteOBlocoSaiNulo(String nome) {
        Socio s = socioPessoaFisica();
        s.setRepresentanteLegal("***000000**");
        s.setQualificacaoRepresentanteLegal("00");
        s.setNomeRepresentante(nome);

        assertNull(new SocioResponseDTO(s, QUALIFICACOES, PAISES).representanteLegal());
    }

    @Test
    void comRepresentanteOBlocoTraNomeCpfEQualificacao() {
        Socio s = socioPessoaFisica();
        s.setRepresentanteLegal("***654321**");
        s.setNomeRepresentante("BELTRANO");
        s.setQualificacaoRepresentanteLegal("05");

        var representante = new SocioResponseDTO(s, QUALIFICACOES, PAISES).representanteLegal();

        assertEquals("***654321**", representante.cpf());
        assertEquals("BELTRANO", representante.nome());
        assertEquals("05", representante.qualificacao().codigo());
        assertEquals("Administrador", representante.qualificacao().descricao());
    }
}
