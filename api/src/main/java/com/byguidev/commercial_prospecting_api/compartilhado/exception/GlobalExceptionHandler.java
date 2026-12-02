package com.byguidev.commercial_prospecting_api.compartilhado.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BindException.class)
    public ResponseEntity<Map<String, String>> filtroInvalidoHandler(BindException e) {
        LinkedHashMap<String, String> campos = new LinkedHashMap<>();
        e.getFieldErrors().forEach(error -> campos.put(error.getField(), error.getDefaultMessage()));
        return ResponseEntity.badRequest().body(campos);
    }

    @ExceptionHandler(ParametroInvalidoException.class)
    public ResponseEntity<Map<String, String>> parametroInvalidoHandler(ParametroInvalidoException e) {
        return ResponseEntity.badRequest().body(Map.of(e.getCampo(), e.getMessage()));
    }

    // sem isso, a falta de um @RequestParam obrigatório sairia no formato padrão do spring, diferente dos demais 400
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, String>> parametroAusenteHandler(MissingServletRequestParameterException e) {
        return ResponseEntity.badRequest().body(Map.of(e.getParameterName(), e.getParameterName() + " é obrigatório"));
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<Map<String, String>> naoEncontradoHandler(RecursoNaoEncontradoException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(e.getCampo(), e.getMessage()));
    }
}