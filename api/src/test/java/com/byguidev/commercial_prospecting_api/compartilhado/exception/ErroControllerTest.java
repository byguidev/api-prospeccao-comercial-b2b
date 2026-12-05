package com.byguidev.commercial_prospecting_api.compartilhado.exception;

import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ErroControllerTest {
    private final ErroController controller = new ErroController();

    private static MockHttpServletRequest erro(int status, String caminho) {
        var request = new MockHttpServletRequest("GET", "/error");
        request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, status);
        request.setAttribute(RequestDispatcher.ERROR_REQUEST_URI, caminho);
        return request;
    }

    // ex.: o 400 que o Tomcat gera para um pedido malformado, antes de chegar ao Spring MVC
    @Test
    void erroDoTomcatSaiNoFormatoPadrao() {
        var resposta = controller.erro(erro(400, "/estabelecimentos/x"));
        var problema = (ProblemDetail) resposta.getBody();

        assertEquals(MediaType.APPLICATION_PROBLEM_JSON, resposta.getHeaders().getContentType());
        assertEquals(400, problema.getStatus());
        assertEquals("PARAMETRO_INVALIDO", problema.getProperties().get("codigo"));
        assertEquals("/estabelecimentos/x", problema.getInstance().toString());
    }

    @Test
    void erroInternoForaDoSpringMvcEhGenerico() {
        var request = erro(500, "/situacao");
        request.setAttribute(RequestDispatcher.ERROR_EXCEPTION, new IllegalStateException("SELECT secreto"));

        var problema = (ProblemDetail) controller.erro(request).getBody();

        assertEquals("ERRO_INTERNO", problema.getProperties().get("codigo"));
        assertEquals(CodigoErro.ERRO_INTERNO.mensagemPadrao(), problema.getDetail());
    }

    // ninguém deveria chamar /error direto: para quem chama, é uma rota que não existe
    @Test
    void chamadaDiretaSemErroEhRotaInexistente() {
        var problema = (ProblemDetail) controller.erro(new MockHttpServletRequest("GET", "/error")).getBody();

        assertEquals(404, problema.getStatus());
        assertEquals("ROTA_INEXISTENTE", problema.getProperties().get("codigo"));
    }
}
