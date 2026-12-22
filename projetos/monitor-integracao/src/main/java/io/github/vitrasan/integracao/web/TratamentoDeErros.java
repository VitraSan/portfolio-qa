package io.github.vitrasan.integracao.web;

import io.github.vitrasan.integracao.dominio.Recusa;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Todo erro sai em um dos dois formatos do contrato: {@code {erro}} ou {@code {erros}}. */
@RestControllerAdvice
class TratamentoDeErros {

    private static final Logger LOG = LoggerFactory.getLogger(TratamentoDeErros.class);

    record ErroUnico(String erro) { }

    record ErrosValidacao(List<String> erros) { }

    @ExceptionHandler
    ResponseEntity<Object> recusa(Recusa e) {
        HttpStatus status = switch (e.tipo()) {
            case DADOS_INVALIDOS -> HttpStatus.BAD_REQUEST;
            case NAO_AUTORIZADO -> HttpStatus.UNAUTHORIZED;
            case NAO_ENCONTRADO -> HttpStatus.NOT_FOUND;
            case CONFLITO -> HttpStatus.CONFLICT;
        };
        return ResponseEntity.status(status).body(e.erros().isEmpty() ? new ErroUnico(e.getMessage()) : new ErrosValidacao(e.erros()));
    }

    @ExceptionHandler
    ResponseEntity<ErroUnico> jsonInvalido(HttpMessageNotReadableException e) {
        return erro(HttpStatus.BAD_REQUEST, "JSON inválido");
    }

    /** O único parâmetro tipado é o id: se não é número, não existe. */
    @ExceptionHandler
    ResponseEntity<ErroUnico> idInvalido(MethodArgumentTypeMismatchException e) {
        return erro(HttpStatus.NOT_FOUND, Recusa.naoEncontrada().getMessage());
    }

    /** Dois envios iguais ao mesmo tempo: os dois passam pela consulta, e a restrição UNIQUE barra o segundo. */
    @ExceptionHandler
    ResponseEntity<ErroUnico> duplicado(DuplicateKeyException e) {
        return erro(HttpStatus.CONFLICT, "Apontamento já recebido para esta ordem e VIN");
    }

    @ExceptionHandler
    ResponseEntity<ErroUnico> demais(Exception e) {
        if (e instanceof ErrorResponse conhecido) {
            boolean semRota = conhecido.getStatusCode().isSameCodeAs(HttpStatus.NOT_FOUND);
            return erro(conhecido.getStatusCode(), semRota ? "Rota não encontrada" : conhecido.getBody().getTitle());
        }
        LOG.error("Erro não tratado", e);
        return erro(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno");
    }

    private static ResponseEntity<ErroUnico> erro(HttpStatusCode status, String mensagem) {
        return ResponseEntity.status(status).body(new ErroUnico(mensagem));
    }
}
