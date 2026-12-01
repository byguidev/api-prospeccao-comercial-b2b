package com.byguidev.commercial_prospecting_api.estabelecimento.dto;

import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EstabelecimentoFiltroRequestTest {
    private static final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private static EstabelecimentoFiltroRequest filtro(String uf, Double capDe, Double capAte, LocalDate de, LocalDate ate) {
        return new EstabelecimentoFiltroRequest(null, null, null, uf, null, null, null, capDe, capAte, de, ate, null, null, null);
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
}
