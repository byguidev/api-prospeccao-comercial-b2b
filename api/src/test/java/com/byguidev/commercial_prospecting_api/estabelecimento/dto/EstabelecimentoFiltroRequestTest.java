package com.byguidev.commercial_prospecting_api.estabelecimento.dto;

import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoRequest;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.constant.SituacaoCadastral;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EstabelecimentoFiltroRequestTest {
    private static final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private static EstabelecimentoFiltroRequest filtro(String uf, Double capDe, Double capAte, LocalDate de, LocalDate ate) {
        return new EstabelecimentoFiltroRequest(null, null, null, uf, null, null, null, capDe, capAte, de, ate, null, null, null);
    }

    private static EstabelecimentoFiltroRequest filtroDeCodigos(String cnaePrincipal, List<String> cnaesSecundarios,
                                                                String municipio, String natureza) {
        return new EstabelecimentoFiltroRequest(null, cnaePrincipal, cnaesSecundarios, null, municipio, null, null,
                null, null, null, null, null, null, natureza);
    }

    private static EstabelecimentoFiltroRequest filtroDeSituacao(SituacaoCadastral situacao) {
        return new EstabelecimentoFiltroRequest(null, null, null, null, null, situacao, null, null, null, null, null, null, null, null);
    }

    private static Set<String> camposInvalidos(Object request) {
        return validator.validate(request).stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }

    @Test
    void ufInexistenteEhRejeitada() {
        assertTrue(camposInvalidos(filtro("XX", null, null, null, null)).contains("uf"));
    }

    @Test
    void ufExistenteEExteriorSaoAceitas() {
        assertTrue(camposInvalidos(filtro("sp", null, null, null, null)).isEmpty());
        assertTrue(camposInvalidos(filtro("EX", null, null, null, null)).isEmpty());
    }

    @Test
    void capitalInvertidoEhRejeitado() {
        assertTrue(camposInvalidos(filtro(null, 500.0, 100.0, null, null)).contains("capitalSocialValido"));
    }

    @Test
    void datasInvertidasSaoRejeitadas() {
        var f = filtro(null, null, null, LocalDate.of(2020, 1, 1), LocalDate.of(2019, 1, 1));
        assertTrue(camposInvalidos(f).contains("dataInicioAtividadeValida"));
    }

    @Test
    void intervalosAbertosOuCorretosSaoAceitos() {
        assertTrue(camposInvalidos(filtro(null, 100.0, null, LocalDate.of(2020, 1, 1), null)).isEmpty());
        assertTrue(camposInvalidos(filtro(null, 100.0, 500.0, LocalDate.of(2019, 1, 1), LocalDate.of(2020, 1, 1))).isEmpty());
    }

    @Test
    void paginaNegativaETamanhoZeroSaoRejeitados() {
        assertEquals(Set.of("page", "size"), camposInvalidos(new PaginacaoRequest(-1, 0)));
    }

    @Test
    void paginacaoVaziaEhAceita() {
        assertTrue(camposInvalidos(new PaginacaoRequest(null, null)).isEmpty());
    }

    @Test
    void semSituacaoCadastralUsaAtiva() {
        assertEquals(SituacaoCadastral.ATIVA, filtroDeSituacao(null).situacaoCadastral());
    }

    @Test
    void situacaoCadastralInformadaEhMantida() {
        assertEquals(SituacaoCadastral.BAIXADA, filtroDeSituacao(SituacaoCadastral.BAIXADA).situacaoCadastral());
    }

    @Test
    void ufComEspacosEMinusculasEhNormalizadaEAceita() {
        var f = filtro(" sp ", null, null, null, null);
        assertEquals("SP", f.uf());
        assertTrue(camposInvalidos(f).isEmpty());
    }

    @Test
    void ufEmBrancoNaoFiltra() {
        var f = filtro("   ", null, null, null, null);
        assertNull(f.uf());
        assertTrue(camposInvalidos(f).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"123", "12345678", "abcdefg"})
    void cnaePrincipalForaDoFormatoEhRejeitado(String cnae) {
        assertTrue(camposInvalidos(filtroDeCodigos(cnae, null, null, null)).contains("cnaeFiscalPrincipal"));
    }

    @Test
    void municipioENaturezaForaDoFormatoSaoRejeitados() {
        assertEquals(Set.of("municipio", "naturezaJuridica"), camposInvalidos(filtroDeCodigos(null, null, "123", "12a4")));
    }

    @Test
    void codigosNoFormatoSaoAceitos() {
        assertTrue(camposInvalidos(filtroDeCodigos("6201501", List.of("6202300"), "7107", "2062")).isEmpty());
    }

    @Test
    void maisDeDezCnaesSecundariosSaoRejeitados() {
        assertTrue(camposInvalidos(filtroDeCodigos(null, Collections.nCopies(11, "6201501"), null, null))
                .contains("cnaeFiscalSecundaria"));
        assertTrue(camposInvalidos(filtroDeCodigos(null, Collections.nCopies(10, "6201501"), null, null)).isEmpty());
    }

    // um item curto viraria um like que casa com quase tudo
    @Test
    void cnaeSecundarioForaDoFormatoEhRejeitado() {
        var campos = camposInvalidos(filtroDeCodigos(null, List.of("6201501", "1"), null, null));
        assertEquals(1, campos.size());
        assertTrue(campos.iterator().next().startsWith("cnaeFiscalSecundaria[1]"));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -1.0})
    void capitalSocialZeroOuNegativoEhRejeitado(double capital) {
        assertEquals(Set.of("capitalSocialDe", "capitalSocialAte"), camposInvalidos(filtro(null, capital, capital, null, null)));
    }

    @Test
    void dataInicioDeHojeOuFuturaEhRejeitada() {
        var hoje = LocalDate.now();
        assertTrue(camposInvalidos(filtro(null, null, null, hoje, null)).contains("dataInicioAtividadeDe"));
        assertTrue(camposInvalidos(filtro(null, null, null, hoje.plusDays(1), null)).contains("dataInicioAtividadeDe"));
    }

    @Test
    void dataInicioAteHojeEhAceitaEFuturaRejeitada() {
        var hoje = LocalDate.now();
        assertTrue(camposInvalidos(filtro(null, null, null, null, hoje)).isEmpty());
        assertTrue(camposInvalidos(filtro(null, null, null, null, hoje.plusDays(1))).contains("dataInicioAtividadeAte"));
    }
}
