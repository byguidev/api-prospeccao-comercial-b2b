package com.byguidev.commercial_prospecting_api.compartilhado.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

// catálogo dos códigos de erro da API (RNF06). o código é estável: quem integra trata o erro por ele, e não pelo texto
@Getter
@RequiredArgsConstructor
public enum CodigoErro {
    PARAMETRO_INVALIDO(HttpStatus.BAD_REQUEST, "Parâmetro inválido"),
    RECURSO_NAO_ENCONTRADO(HttpStatus.NOT_FOUND, "Recurso não encontrado"),
    ROTA_INEXISTENTE(HttpStatus.NOT_FOUND, "Rota inexistente"),
    METODO_NAO_PERMITIDO(HttpStatus.METHOD_NOT_ALLOWED, "Método não permitido"),
    FORMATO_NAO_ACEITO(HttpStatus.NOT_ACCEPTABLE, "Formato não aceito"),
    LIMITE_EXPORTACAO_EXCEDIDO(HttpStatus.UNPROCESSABLE_CONTENT, "Limite de exportação excedido"),
    BANCO_INDISPONIVEL(HttpStatus.SERVICE_UNAVAILABLE, "Banco de dados indisponível"),
    ERRO_INTERNO(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno");

    private final HttpStatus status;
    private final String titulo;

    // para os erros que chegam só com o status (os do próprio Spring e os que passam pelo /error). um 404 que não veio
    // de um recurso nosso é rota inexistente; os demais 4xx são tratados como parâmetro inválido, e os 5xx como erro interno
    public static CodigoErro doStatus(int status) {
        return switch (status) {
            case 404 -> ROTA_INEXISTENTE;
            case 405 -> METODO_NAO_PERMITIDO;
            case 406 -> FORMATO_NAO_ACEITO;
            case 422 -> LIMITE_EXPORTACAO_EXCEDIDO;
            case 503 -> BANCO_INDISPONIVEL;
            default -> status >= 500 ? ERRO_INTERNO : PARAMETRO_INVALIDO;
        };
    }

    // mensagem genérica, usada quando o erro não tem uma mais específica. nunca leva texto vindo de uma exceção
    public String mensagemPadrao() {
        return switch (this) {
            case PARAMETRO_INVALIDO -> "Um ou mais parâmetros são inválidos.";
            case RECURSO_NAO_ENCONTRADO -> "O recurso pedido não existe na base.";
            case ROTA_INEXISTENTE -> "Nenhuma rota corresponde ao caminho pedido.";
            case METODO_NAO_PERMITIDO -> "A API só aceita consultas (GET).";
            case FORMATO_NAO_ACEITO -> "A rota não produz o formato pedido no cabeçalho Accept.";
            case LIMITE_EXPORTACAO_EXCEDIDO -> "O resultado passa do limite de exportação.";
            case BANCO_INDISPONIVEL -> "O banco de dados está indisponível; tente de novo em instantes.";
            case ERRO_INTERNO -> "Erro interno; o detalhe foi registrado no log do servidor.";
        };
    }
}
