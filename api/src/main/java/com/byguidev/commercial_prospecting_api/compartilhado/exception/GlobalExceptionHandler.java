package com.byguidev.commercial_prospecting_api.compartilhado.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.tomcat.util.http.InvalidParameterException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.temporal.Temporal;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

// todos os erros saem no mesmo formato (RNF06): Problem Details com "codigo" e, quando há parâmetros envolvidos,
// "erros" com campo e mensagem. o ResponseEntityExceptionHandler cobre as exceções do próprio Spring (405, 406, rota
// inexistente...), e o handleExceptionInternal as passa todas pelo mesmo formato. nenhuma resposta leva nome de classe,
// SQL ou caminho; os erros inesperados vão para o log com a pilha completa
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    // validação dos filtros e da paginação (@Valid @ModelAttribute)
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        return parametrosInvalidos(e, caminho(request));
    }

    // um BindException fora do @ModelAttribute (o MethodArgumentNotValidException acima é o caso comum)
    @ExceptionHandler(BindException.class)
    public ResponseEntity<Object> filtroInvalidoHandler(BindException e, HttpServletRequest request) {
        return parametrosInvalidos(e, request.getRequestURI());
    }

    @Override
    protected ResponseEntity<Object> handleMissingServletRequestParameter(MissingServletRequestParameterException e,
                                                                          HttpHeaders headers, HttpStatusCode status,
                                                                          WebRequest request) {
        CampoErro erro = new CampoErro(e.getParameterName(), e.getParameterName() + " é obrigatório");
        return Problemas.resposta(Problemas.corpo(CodigoErro.PARAMETRO_INVALIDO, status, null, List.of(erro)), caminho(request));
    }

    @ExceptionHandler(ParametroInvalidoException.class)
    public ResponseEntity<Object> parametroInvalidoHandler(ParametroInvalidoException e, HttpServletRequest request) {
        return comCampo(CodigoErro.PARAMETRO_INVALIDO, null, e.getCampo(), e.getMessage(), request);
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<Object> naoEncontradoHandler(RecursoNaoEncontradoException e, HttpServletRequest request) {
        return comCampo(CodigoErro.RECURSO_NAO_ENCONTRADO, e.getMessage(), e.getCampo(), e.getMessage(), request);
    }

    @ExceptionHandler(LimiteExportacaoExcedidoException.class)
    public ResponseEntity<Object> limiteExportacaoHandler(LimiteExportacaoExcedidoException e, HttpServletRequest request) {
        CodigoErro codigo = CodigoErro.LIMITE_EXPORTACAO_EXCEDIDO;
        return Problemas.resposta(Problemas.corpo(codigo, codigo.getStatus(), e.getMessage(), null), request.getRequestURI());
    }

    // o Tomcat lança ao ler a query string quando um parâmetro não decodifica (um '%' solto, por exemplo) ou quando há
    // mais parâmetros do que ele aceita. é erro de quem chamou. a mensagem do Tomcat traz o nome e o valor do parâmetro,
    // possivelmente corrompidos: não vai para a resposta
    @ExceptionHandler(InvalidParameterException.class)
    public ResponseEntity<Object> parametrosMalformadosHandler(InvalidParameterException e, HttpServletRequest request) {
        CodigoErro codigo = CodigoErro.PARAMETRO_INVALIDO;
        String detalhe = "A query string tem um parâmetro malformado (por exemplo, um '%' sem os dois dígitos "
                + "hexadecimais que deveriam segui-lo) ou mais parâmetros do que o servidor aceita.";
        return Problemas.resposta(Problemas.corpo(codigo, codigo.getStatus(), detalhe, null), request.getRequestURI());
    }

    // banco fora do ar ou sem conexão livre: 503, porque tentar de novo pode dar certo
    @ExceptionHandler({DataAccessResourceFailureException.class, CannotCreateTransactionException.class})
    public ResponseEntity<Object> bancoIndisponivelHandler(Exception e, HttpServletRequest request,
                                                          HttpServletResponse response) {
        return inesperado(CodigoErro.BANCO_INDISPONIVEL, e, request, response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> erroInternoHandler(Exception e, HttpServletRequest request, HttpServletResponse response) {
        return inesperado(CodigoErro.ERRO_INTERNO, e, request, response);
    }

    // ponto único das exceções do Spring: troca o título e o detail (em inglês, às vezes com o caminho ou o valor pedido)
    // pelos do catálogo e acrescenta o código
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object body, HttpHeaders headers,
                                                             HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            log.error("Erro do framework ao atender {}", caminho(request), e);
        }
        CodigoErro codigo = CodigoErro.doStatus(status.value());
        return Problemas.resposta(Problemas.corpo(codigo, status, null, null), caminho(request));
    }

    private ResponseEntity<Object> inesperado(CodigoErro codigo, Exception e, HttpServletRequest request,
                                              HttpServletResponse response) {
        log.error("Erro ao atender {} {}", request.getMethod(), request.getRequestURI(), e);
        // a exportação em CSV já pode ter começado a responder: aí não há mais como mudar o status nem o corpo
        if (response.isCommitted()) {
            return null;
        }
        return Problemas.resposta(Problemas.corpo(codigo, codigo.getStatus(), null, null), request.getRequestURI());
    }

    private static ResponseEntity<Object> comCampo(CodigoErro codigo, String detalhe, String campo, String mensagem,
                                                   HttpServletRequest request) {
        ProblemDetail problema = Problemas.corpo(codigo, codigo.getStatus(), detalhe, List.of(new CampoErro(campo, mensagem)));
        return Problemas.resposta(problema, request.getRequestURI());
    }

    private static ResponseEntity<Object> parametrosInvalidos(BindException e, String caminho) {
        List<CampoErro> erros = e.getFieldErrors().stream()
                .map(f -> new CampoErro(f.getField(), mensagem(f)))
                .toList();
        CodigoErro codigo = CodigoErro.PARAMETRO_INVALIDO;
        return Problemas.resposta(Problemas.corpo(codigo, codigo.getStatus(), null, erros), caminho);
    }

    // a mensagem de conversão do Spring traz o nome completo das classes (RNF06): a de tipo errado é escrita aqui
    static String mensagem(FieldError erro) {
        if (!erro.contains(TypeMismatchException.class)) {
            return erro.getDefaultMessage();
        }
        Class<?> tipo = erro.unwrap(TypeMismatchException.class).getRequiredType();
        String campo = erro.getField();
        if (tipo == null) {
            return campo + " tem um valor inválido";
        }
        if (tipo.isEnum()) {
            String valores = Arrays.stream(tipo.getEnumConstants()).map(c -> ((Enum<?>) c).name())
                    .collect(Collectors.joining(", "));
            return campo + " deve ser um de: " + valores;
        }
        if (Number.class.isAssignableFrom(tipo) || (tipo.isPrimitive() && tipo != boolean.class && tipo != char.class)) {
            return campo + " deve ser um número";
        }
        if (Temporal.class.isAssignableFrom(tipo)) {
            return campo + " deve ser uma data no formato AAAA-MM-DD";
        }
        return campo + " tem um valor inválido";
    }

    private static String caminho(WebRequest request) {
        return request instanceof ServletWebRequest servlet ? servlet.getRequest().getRequestURI() : null;
    }
}
