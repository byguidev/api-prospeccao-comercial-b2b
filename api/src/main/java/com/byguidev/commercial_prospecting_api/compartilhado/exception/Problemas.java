package com.byguidev.commercial_prospecting_api.compartilhado.exception;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import java.net.URI;
import java.util.List;

// monta o corpo de erro padrão (RNF06): Problem Details (RFC 9457) com as extensões "codigo" e, quando o erro aponta
// parâmetros, "erros". o detail nunca leva a mensagem de uma exceção do framework ou do banco
public final class Problemas {
    private Problemas() {
    }

    public static ProblemDetail corpo(CodigoErro codigo, HttpStatusCode status, String detalhe, List<CampoErro> erros) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe == null ? codigo.mensagemPadrao() : detalhe);
        problema.setTitle(codigo.getTitulo());
        problema.setProperty("codigo", codigo.name());
        if (erros != null && !erros.isEmpty()) {
            problema.setProperty("erros", erros);
        }
        return problema;
    }

    // o tipo é fixado: um cliente que pede só text/csv (a exportação do RF05) receberia 406 no lugar do erro
    public static ResponseEntity<Object> resposta(ProblemDetail problema, String caminho) {
        if (problema.getInstance() == null && caminho != null) {
            problema.setInstance(URI.create(caminho));
        }
        HttpHeaders cabecalhos = new HttpHeaders();
        cabecalhos.setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        return ResponseEntity.status(problema.getStatus()).headers(cabecalhos).body(problema);
    }
}
