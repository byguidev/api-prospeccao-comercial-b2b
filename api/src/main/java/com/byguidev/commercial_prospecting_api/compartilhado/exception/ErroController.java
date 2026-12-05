package com.byguidev.commercial_prospecting_api.compartilhado.exception;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// substitui o /error do Spring Boot (RNF06). atende o que não passa pelo GlobalExceptionHandler: erro num filtro ou um
// sendError do próprio Tomcat. aceita qualquer método porque o Tomcat repassa o pedido com o método original; não é
// uma rota de dados (o SomenteLeituraTest o deixa de fora por isso)
@Slf4j
@RestController
public class ErroController implements ErrorController {

    @RequestMapping("${server.error.path:/error}")
    public ResponseEntity<Object> erro(HttpServletRequest request) {
        Object status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        Object caminho = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
        // chamado direto, sem um erro por trás: para quem chamou, é uma rota que não existe
        int codigoHttp = status instanceof Integer s ? s : 404;
        if (codigoHttp >= 500) {
            log.error("Erro fora do Spring MVC ao atender {}", caminho,
                    (Throwable) request.getAttribute(RequestDispatcher.ERROR_EXCEPTION));
        }
        CodigoErro codigo = CodigoErro.doStatus(codigoHttp);
        return Problemas.resposta(Problemas.corpo(codigo, HttpStatusCode.valueOf(codigoHttp), null, null),
                caminho == null ? request.getRequestURI() : caminho.toString());
    }
}
