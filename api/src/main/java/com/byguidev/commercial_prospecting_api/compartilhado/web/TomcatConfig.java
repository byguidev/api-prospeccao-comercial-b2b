package com.byguidev.commercial_prospecting_api.compartilhado.web;

import org.apache.catalina.Container;
import org.apache.catalina.Context;
import org.apache.catalina.Pipeline;
import org.apache.catalina.Valve;
import org.apache.catalina.core.StandardHost;
import org.apache.catalina.valves.ErrorReportValve;
import org.apache.tomcat.util.buf.EncodedSolidusHandling;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

// ajustes do Tomcat que mantêm os erros no formato da API (RNF06).
// vem depois do customizador do Spring Boot (a ordem mais baixa): ele adiciona uma ErrorReportValve comum ao host, e
// aqui ela é trocada pela que escreve JSON
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class TomcatConfig implements WebServerFactoryCustomizer<TomcatServletWebServerFactory> {

    @Override
    public void customize(TomcatServletWebServerFactory factory) {
        // por padrão o Tomcat recusa um caminho com barra codificada (%2F) com um 400 dele, fora do formato da API.
        // com passthrough o pedido chega ao Spring sem decodificar a barra: o CNPJ mascarado vai inteiro para a
        // validação e vira 400 PARAMETRO_INVALIDO (RN02.1). a barra sem codificação continua dividindo o caminho (404)
        factory.addConnectorCustomizers(conector ->
                conector.setEncodedSolidusHandling(EncodedSolidusHandling.PASS_THROUGH.getValue()));
        factory.addContextCustomizers(TomcatConfig::trocarValvulaDeErros);
    }

    // o host só cria a válvula padrão no start se não houver uma da classe dele (errorReportValveClass); apontar para a
    // nossa evita que a original reapareça depois, no fim do pipeline, onde ela escreveria primeiro
    static void trocarValvulaDeErros(Context contexto) {
        Container pai = contexto.getParent();
        if (pai instanceof StandardHost host) {
            host.setErrorReportValveClass(ErroProblemDetailsValve.class.getName());
        }
        Pipeline pipeline = pai.getPipeline();
        for (Valve valvula : pipeline.getValves()) {
            if (valvula.getClass() == ErrorReportValve.class) {
                pipeline.removeValve(valvula);
            }
        }
        pipeline.addValve(new ErroProblemDetailsValve());
    }
}
