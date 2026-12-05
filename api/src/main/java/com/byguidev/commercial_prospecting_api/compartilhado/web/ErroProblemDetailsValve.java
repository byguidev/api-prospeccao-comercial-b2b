package com.byguidev.commercial_prospecting_api.compartilhado.web;

import com.byguidev.commercial_prospecting_api.compartilhado.exception.CodigoErro;
import org.apache.catalina.connector.Request;
import org.apache.catalina.connector.Response;
import org.apache.catalina.valves.ErrorReportValve;

import java.io.IOException;
import java.io.PrintWriter;

// escreve em JSON (Problem Details, como o resto da API, RNF06) os erros que o próprio Tomcat gera antes de o pedido
// chegar à aplicação, como um caminho com percent-encoding inválido (/%zz), e que a página de erro do contexto (o
// ErroController) não alcança. no lugar da página HTML do Tomcat. sem pilha, versão, caminho nem mensagem de exceção
public class ErroProblemDetailsValve extends ErrorReportValve {

    public ErroProblemDetailsValve() {
        setShowReport(false);
        setShowServerInfo(false);
    }

    @Override
    protected void report(Request request, Response response, Throwable throwable) {
        int status = response.getStatus();
        // as mesmas condições da válvula original: só erros, uma vez, e só se a aplicação ainda não escreveu o corpo
        if (status < 400 || response.getContentWritten() > 0 || !response.setErrorReported()) {
            return;
        }
        try {
            response.setContentType("application/problem+json");
            response.setCharacterEncoding("UTF-8");
            PrintWriter escritor = response.getReporter();
            if (escritor != null) {
                escritor.write(corpo(status));
                response.finishResponse();
            }
        } catch (IOException | IllegalStateException e) {
            // a resposta já não pode ser escrita (conexão fechada, por exemplo): não há mais o que fazer
        }
    }

    // o corpo sai do catálogo de erros da API, com texto fixo: nunca da exceção nem do pedido
    static String corpo(int status) {
        CodigoErro codigo = CodigoErro.doStatus(status);
        return "{\"type\":\"about:blank\",\"title\":\"" + escapar(codigo.getTitulo()) + "\",\"status\":" + status
                + ",\"detail\":\"" + escapar(codigo.mensagemPadrao()) + "\",\"codigo\":\"" + codigo.name() + "\"}";
    }

    private static String escapar(String texto) {
        return texto.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
