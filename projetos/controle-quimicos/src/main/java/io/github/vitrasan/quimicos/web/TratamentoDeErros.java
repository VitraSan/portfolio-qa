package io.github.vitrasan.quimicos.web;

import io.github.vitrasan.quimicos.RegraVioladaException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class TratamentoDeErros {

    /** {@code erro} traz tudo num texto só, para exibir; {@code erros} traz um item por problema. */
    record Erro(String erro, List<String> erros) { }

    @ExceptionHandler
    ResponseEntity<Erro> regraViolada(RegraVioladaException e) {
        HttpStatus status = switch (e.tipo()) {
            case DADOS_INVALIDOS -> HttpStatus.BAD_REQUEST;
            case NAO_ENCONTRADO -> HttpStatus.NOT_FOUND;
            case CONFLITO -> HttpStatus.CONFLICT;
            case SALDO_INSUFICIENTE -> HttpStatus.UNPROCESSABLE_CONTENT;
        };
        return ResponseEntity.status(status).body(new Erro(e.getMessage(), e.erros()));
    }

    @ExceptionHandler
    ResponseEntity<Erro> jsonInvalido(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(new Erro("JSON inválido", List.of("JSON inválido")));
    }
}
