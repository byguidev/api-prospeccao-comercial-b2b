package com.byguidev.commercial_prospecting_api.compartilhado.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.validation.MapBindingResult;
import org.springframework.web.bind.MissingServletRequestParameterException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    @Test
    void bindExceptionDevolve400ComCampoEMensagem() {
        var resultado = new MapBindingResult(new HashMap<>(), "filtros");
        resultado.addError(new FieldError("filtros", "uf", "uf inexistente"));
        resultado.addError(new FieldError("filtros", "page", "page deve ser >= 0"));

        var resposta = new GlobalExceptionHandler().filtroInvalidoHandler(new BindException(resultado));

        assertEquals(HttpStatus.BAD_REQUEST, resposta.getStatusCode());
        Map<String, String> corpo = resposta.getBody();
        assertEquals(List.of("uf", "page"), List.copyOf(corpo.keySet()));
        assertEquals("uf inexistente", corpo.get("uf"));
        assertEquals("page deve ser >= 0", corpo.get("page"));
    }

    @Test
    void parametroInvalidoDevolve400ComCampoEMensagem() {
        var resposta = new GlobalExceptionHandler()
                .parametroInvalidoHandler(new ParametroInvalidoException("cnpj", "cnpj com dígito verificador inválido"));

        assertEquals(HttpStatus.BAD_REQUEST, resposta.getStatusCode());
        assertEquals(Map.of("cnpj", "cnpj com dígito verificador inválido"), resposta.getBody());
    }

    @Test
    void parametroAusenteDevolve400NoMesmoFormato() {
        var resposta = new GlobalExceptionHandler()
                .parametroAusenteHandler(new MissingServletRequestParameterException("cnpj", "String"));

        assertEquals(HttpStatus.BAD_REQUEST, resposta.getStatusCode());
        assertEquals(Map.of("cnpj", "cnpj é obrigatório"), resposta.getBody());
    }

    @Test
    void recursoNaoEncontradoDevolve404ComCampoEMensagem() {
        var resposta = new GlobalExceptionHandler()
                .naoEncontradoHandler(new RecursoNaoEncontradoException("cnpj", "cnpj não encontrado na base"));

        assertEquals(HttpStatus.NOT_FOUND, resposta.getStatusCode());
        assertEquals(Map.of("cnpj", "cnpj não encontrado na base"), resposta.getBody());
    }
}
