package io.github.vitrasan.etiquetas.web;

import io.github.vitrasan.etiquetas.dominio.ErroNegocio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
class TratamentoDeErros {

    record Erro(String codigo, String mensagem) { }

    @ExceptionHandler
    ResponseEntity<Erro> regra(ErroNegocio e) {
        return ResponseEntity.status(status(e.codigo())).body(new Erro(e.codigo().name(), e.getMessage()));
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Erro jsonInvalido(HttpMessageNotReadableException e) {
        return new Erro("JSON_INVALIDO", "Corpo da requisição não é um JSON válido");
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    Erro rotaInexistente(NoResourceFoundException e) {
        return new Erro("ROTA_NAO_ENCONTRADA", "Rota não encontrada");
    }

    private static HttpStatus status(ErroNegocio.Codigo codigo) {
        return switch (codigo) {
            case VIN_INVALIDO, MODELO_INVALIDO, ANO_INVALIDO, QUANTIDADE_INVALIDA, ETIQUETAS_INVALIDAS, MOTIVO_OBRIGATORIO ->
                    HttpStatus.BAD_REQUEST;
            case NAO_AUTENTICADO -> HttpStatus.UNAUTHORIZED;
            case SEM_PERMISSAO -> HttpStatus.FORBIDDEN;
            case VEICULO_NAO_ENCONTRADO -> HttpStatus.NOT_FOUND;
            case VEICULO_DUPLICADO, JA_IMPRESSO, NAO_IMPRESSO, LIMITE_REIMPRESSOES, ESTOQUE_INSUFICIENTE -> HttpStatus.CONFLICT;
        };
    }
}
