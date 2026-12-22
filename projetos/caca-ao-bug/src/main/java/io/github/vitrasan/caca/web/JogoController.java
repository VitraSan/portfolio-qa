package io.github.vitrasan.caca.web;

import io.github.vitrasan.caca.regra.Apontamento;
import io.github.vitrasan.caca.regra.Defeito;
import io.github.vitrasan.caca.regra.Regra;
import io.github.vitrasan.caca.regra.Resultado;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/versoes")
class JogoController {

    /** Acima disso a conta de peças estouraria o inteiro, o que seria um 13º defeito. */
    private static final int MAXIMO = 1_000_000;

    record Entrada(LocalDate data, LocalTime inicio, LocalTime fim, Integer boas, Integer refugo, Integer meta) {
        Apontamento paraApontamento() {
            if (Stream.of(data, inicio, fim, boas, refugo, meta).anyMatch(Objects::isNull)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Preencha todos os campos.");
            }
            if (data.getYear() < 1900 || data.getYear() > 2999) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use uma data entre 1900 e 2999.");
            }
            if (Stream.of(boas, refugo, meta).anyMatch(n -> Math.abs((long) n) > MAXIMO)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use números de até 1.000.000.");
            }
            return new Apontamento(data, inicio, fim, boas, refugo, meta);
        }
    }

    record Achado(String descricao, String tecnica, Resultado esperado) { }

    /** {@code achado} só vem quando a entrada faz a versão responder diferente do que a especificação manda. */
    record Tentativa(Resultado resultado, Achado achado) { }

    record Dica(String dica) { }

    private final Regra correta = new Regra();

    @GetMapping
    int quantidade() {
        return Defeito.values().length;
    }

    @PostMapping("/{numero}/tentativas")
    Tentativa tentar(@PathVariable int numero, @RequestBody Entrada entrada) {
        Defeito versao = versao(numero);
        Apontamento a = entrada.paraApontamento();
        Resultado obtido = versao.calcular(a);
        Resultado esperado = correta.calcular(a);
        return new Tentativa(obtido, obtido.equals(esperado) ? null
                : new Achado(versao.descricao(), versao.tecnica(), esperado));
    }

    @GetMapping("/{numero}/dica")
    Dica dica(@PathVariable int numero) {
        return new Dica(versao(numero).dica());
    }

    private static Defeito versao(int numero) {
        if (numero < 1 || numero > Defeito.values().length) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Essa versão não existe.");
        }
        return Defeito.values()[numero - 1];
    }

    @ExceptionHandler
    ProblemDetail recusado(ResponseStatusException e) {
        return ProblemDetail.forStatusAndDetail(e.getStatusCode(), e.getReason());
    }

    @ExceptionHandler
    ProblemDetail ilegivel(HttpMessageNotReadableException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Preencha com data, horas e números inteiros válidos.");
    }
}
