package com.byguidev.commercial_prospecting_api.compartilhado.web;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ErroProblemDetailsValveTest {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Test
    void corpoDoErro400EhProblemDetailsComCodigo() {
        JsonNode corpo = JSON.readTree(ErroProblemDetailsValve.corpo(400));

        assertEquals("about:blank", corpo.get("type").asString());
        assertEquals(400, corpo.get("status").asInt());
        assertEquals("Parâmetro inválido", corpo.get("title").asString());
        assertEquals("PARAMETRO_INVALIDO", corpo.get("codigo").asString());
        assertEquals("Um ou mais parâmetros são inválidos.", corpo.get("detail").asString());
    }

    @Test
    void corpoDeOutrosStatusUsaOCatalogo() {
        assertEquals("ROTA_INEXISTENTE", JSON.readTree(ErroProblemDetailsValve.corpo(404)).get("codigo").asString());
        assertEquals("ERRO_INTERNO", JSON.readTree(ErroProblemDetailsValve.corpo(500)).get("codigo").asString());
        // o status do corpo é o real, mesmo quando o catálogo o agrupa (414 vira PARAMETRO_INVALIDO)
        var corpo = JSON.readTree(ErroProblemDetailsValve.corpo(414));
        assertEquals(414, corpo.get("status").asInt());
        assertEquals("PARAMETRO_INVALIDO", corpo.get("codigo").asString());
    }

    @Test
    void corpoNaoTemDetalhesInternos() {
        String corpo = ErroProblemDetailsValve.corpo(400);

        for (String trecho : new String[]{"Tomcat", "Exception", "java.", "com.byguidev", "instance"}) {
            assertFalse(corpo.contains(trecho), trecho);
        }
    }

    @Test
    void valvulaNaoMostraRelatorioNemVersaoDoServidor() {
        var valvula = new ErroProblemDetailsValve();

        assertFalse(valvula.isShowReport());
        assertFalse(valvula.isShowServerInfo());
    }
}
