package com.byguidev.commercial_prospecting_api.compartilhado.web;

import org.apache.catalina.Valve;
import org.apache.catalina.connector.Connector;
import org.apache.catalina.core.StandardContext;
import org.apache.catalina.core.StandardHost;
import org.apache.catalina.valves.ErrorReportValve;
import org.junit.jupiter.api.Test;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TomcatConfigTest {

    // RNF06/RN02.1: a barra codificada (%2F) chega ao Spring em vez de virar um 400 do próprio Tomcat
    @Test
    void conectorDeixaPassarABarraCodificada() {
        var factory = new TomcatServletWebServerFactory();
        new TomcatConfig().customize(factory);
        var conector = new Connector();

        factory.getConnectorCustomizers().forEach(c -> c.customize(conector));

        assertEquals("passthrough", conector.getEncodedSolidusHandling());
    }

    // o Spring Boot põe no host uma ErrorReportValve comum; ela dá lugar à que escreve JSON, e o host passa a criar a
    // nossa como válvula padrão (senão a original reapareceria no start, no fim do pipeline)
    @Test
    void valvulaComumDeErrosEhTrocadaPelaQueEscreveJson() {
        var host = new StandardHost();
        host.getPipeline().addValve(new ErrorReportValve());
        var contexto = new StandardContext();
        contexto.setParent(host);

        TomcatConfig.trocarValvulaDeErros(contexto);

        List<Class<?>> classes = Arrays.stream(host.getPipeline().getValves()).map(Valve::getClass)
                .<Class<?>>map(c -> c).toList();
        assertEquals(1L, classes.stream().filter(c -> c == ErroProblemDetailsValve.class).count());
        assertEquals(0L, classes.stream().filter(c -> c == ErrorReportValve.class).count());
        assertEquals(ErroProblemDetailsValve.class.getName(), host.getErrorReportValveClass());
    }

    @Test
    void personalizacaoFicaRegistradaNaFabrica() {
        var factory = new TomcatServletWebServerFactory();

        new TomcatConfig().customize(factory);

        assertEquals(1, factory.getContextCustomizers().size());
    }
}
