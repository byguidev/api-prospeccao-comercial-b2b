package com.byguidev.commercial_prospecting_api.compartilhado.exception;

import org.apache.tomcat.util.http.InvalidParameterException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.validation.FieldError;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/estabelecimentos/123");
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    private static ProblemDetail corpo(org.springframework.http.ResponseEntity<Object> resposta) {
        assertEquals(MediaType.APPLICATION_PROBLEM_JSON, resposta.getHeaders().getContentType());
        return (ProblemDetail) resposta.getBody();
    }

    @Test
    void parametroInvalidoTemCodigoECampo() {
        var problema = corpo(handler.parametroInvalidoHandler(
                new ParametroInvalidoException("cnpj", "cnpj com dígito verificador inválido"), request));

        assertEquals(400, problema.getStatus());
        assertEquals("PARAMETRO_INVALIDO", problema.getProperties().get("codigo"));
        assertEquals(List.of(new CampoErro("cnpj", "cnpj com dígito verificador inválido")), problema.getProperties().get("erros"));
        assertEquals("/estabelecimentos/123", problema.getInstance().toString());
    }

    @Test
    void recursoNaoEncontradoTemCodigoProprioEOCampo() {
        var problema = corpo(handler.naoEncontradoHandler(new RecursoNaoEncontradoException("cnpj", "cnpj não encontrado na base"), request));

        assertEquals(404, problema.getStatus());
        assertEquals("RECURSO_NAO_ENCONTRADO", problema.getProperties().get("codigo"));
        assertEquals("cnpj não encontrado na base", problema.getDetail());
    }

    @Test
    void limiteDeExportacaoExcedidoDevolve422ComOLimiteNoDetalhe() {
        var problema = corpo(handler.limiteExportacaoHandler(new LimiteExportacaoExcedidoException(50000), request));

        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT.value(), problema.getStatus());
        assertEquals("LIMITE_EXPORTACAO_EXCEDIDO", problema.getProperties().get("codigo"));
        assertEquals("o resultado passa do limite de exportação de 50000 estabelecimentos; refine os filtros", problema.getDetail());
    }

    @Test
    void bancoForaDoArDevolve503SemAMensagemDaExcecao() {
        var problema = corpo(handler.bancoIndisponivelHandler(
                new DataAccessResourceFailureException("Connection to localhost:5432 refused"), request, response));

        assertEquals(503, problema.getStatus());
        assertEquals("BANCO_INDISPONIVEL", problema.getProperties().get("codigo"));
        assertFalse(problema.getDetail().contains("5432"));
    }

    @Test
    void parametroMalformadoDoTomcatDevolve400SemOTextoDele() {
        var problema = corpo(handler.parametrosMalformadosHandler(
                new InvalidParameterException("Character decoding failed. Parameter [uf] with value [%] has been ignored."), request));

        assertEquals(400, problema.getStatus());
        assertEquals("PARAMETRO_INVALIDO", problema.getProperties().get("codigo"));
        assertFalse(problema.getDetail().contains("Character decoding"));
        assertFalse(problema.getDetail().contains("[uf]"));
    }

    @Test
    void erroInesperadoDevolve500GenericoSemDetalhesInternos() {
        var problema = corpo(handler.erroInternoHandler(
                new IllegalStateException("SELECT * FROM empresas em C:\\servidor\\app"), request, response));

        assertEquals(500, problema.getStatus());
        assertEquals("ERRO_INTERNO", problema.getProperties().get("codigo"));
        assertFalse(problema.getDetail().contains("SELECT"));
        assertFalse(problema.getDetail().contains("C:\\"));
    }

    // a exportação em CSV pode falhar depois de começar a responder: aí não há corpo de erro possível
    @Test
    void respostaJaIniciadaNaoRecebeCorpoDeErro() throws Exception {
        response.getOutputStream().write('x');
        response.flushBuffer();

        assertNull(handler.erroInternoHandler(new IllegalStateException("x"), request, response));
    }

    private static FieldError tipoErrado(String campo, Class<?> tipo) {
        var causa = new TypeMismatchException("abc", tipo);
        return new FieldError("filtros", campo, "abc", true, new String[]{"typeMismatch"}, null,
                "Failed to convert value of type 'java.lang.String' to required type '" + tipo.getName() + "'") {
            @Override
            public boolean contains(Class<?> source) {
                return source.isInstance(causa);
            }

            @Override
            @SuppressWarnings("unchecked")
            public <T> T unwrap(Class<T> source) {
                return (T) causa;
            }
        };
    }

    // RNF06: a mensagem de tipo errado é nossa, sem o nome das classes
    @Test
    void mensagemDeTipoErradoNaoTemNomeDeClasse() {
        assertEquals("situacaoCadastral deve ser um de: NULA, ATIVA, SUSPENSA, INAPTA, BAIXADA",
                GlobalExceptionHandler.mensagem(tipoErrado("situacaoCadastral",
                        com.byguidev.commercial_prospecting_api.estabelecimento.model.constant.SituacaoCadastral.class)));
        assertEquals("capitalSocialDe deve ser um número", GlobalExceptionHandler.mensagem(tipoErrado("capitalSocialDe", Double.class)));
        assertEquals("page deve ser um número", GlobalExceptionHandler.mensagem(tipoErrado("page", Integer.class)));
        assertEquals("dataInicioAtividadeDe deve ser uma data no formato AAAA-MM-DD",
                GlobalExceptionHandler.mensagem(tipoErrado("dataInicioAtividadeDe", LocalDate.class)));
        assertEquals("x tem um valor inválido", GlobalExceptionHandler.mensagem(tipoErrado("x", Object.class)));
    }

    @Test
    void mensagemDeValidacaoComumEhMantida() {
        assertEquals("uf inexistente", GlobalExceptionHandler.mensagem(new FieldError("filtros", "uf", "uf inexistente")));
    }

    @Test
    void codigoPeloStatus() {
        assertEquals(CodigoErro.ROTA_INEXISTENTE, CodigoErro.doStatus(404));
        assertEquals(CodigoErro.METODO_NAO_PERMITIDO, CodigoErro.doStatus(405));
        assertEquals(CodigoErro.FORMATO_NAO_ACEITO, CodigoErro.doStatus(406));
        assertEquals(CodigoErro.PARAMETRO_INVALIDO, CodigoErro.doStatus(400));
        assertEquals(CodigoErro.PARAMETRO_INVALIDO, CodigoErro.doStatus(415));
        assertEquals(CodigoErro.BANCO_INDISPONIVEL, CodigoErro.doStatus(503));
        assertEquals(CodigoErro.ERRO_INTERNO, CodigoErro.doStatus(500));
    }
}
