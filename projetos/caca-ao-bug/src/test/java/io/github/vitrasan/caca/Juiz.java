package io.github.vitrasan.caca;

import io.github.vitrasan.caca.regra.Apontamento;
import io.github.vitrasan.caca.regra.Defeito;
import io.github.vitrasan.caca.regra.Resultado;
import io.github.vitrasan.caca.regra.Resultado.Situacao;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Testa os testes: uma boa lista de casos passa inteira na versão correta e falha em cada versão com defeito.
 * É a ideia do teste de mutação, com defeitos escolhidos a dedo.
 */
final class Juiz {

    /** {@code esperado} é nulo quando a entrada deve ser recusada; o texto do motivo não é conferido. */
    record Caso(String nome, Apontamento entrada, Resultado esperado) {

        boolean passa(Function<Apontamento, Resultado> versao) {
            Resultado obtido = versao.apply(entrada);
            return esperado == null ? obtido.recusa() != null : obtido.equals(esperado);
        }
    }

    private Juiz() { }

    static List<Caso> ler(List<String> linhas) {
        List<Caso> casos = new ArrayList<>();
        linhas.stream().filter(l -> !l.isBlank() && !l.startsWith("#")).skip(1).forEach(l -> {
            try {
                casos.add(caso(l.split(";", -1)));
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("linha ilegível: " + l, e);
            }
        });
        return casos;
    }

    private static Caso caso(String[] c) {
        Apontamento entrada = new Apontamento(LocalDate.parse(c[1]), LocalTime.parse(c[2]), LocalTime.parse(c[3]),
                Integer.parseInt(c[4]), Integer.parseInt(c[5]), Integer.parseInt(c[6]));
        return new Caso(c[0], entrada, c[7].equals("RECUSADO") ? null : new Resultado(Integer.valueOf(c[7]), LocalDate.parse(c[8]),
                Integer.valueOf(c[9]), new BigDecimal(c[10]), Situacao.valueOf(c[11]), Integer.valueOf(c[12]), null));
    }

    /** Para cada defeito, os casos que o pegam. Lista vazia: escapou. */
    static Map<Defeito, List<String>> julgar(List<Caso> casos) {
        Map<Defeito, List<String>> placar = new TreeMap<>();
        Stream.of(Defeito.values()).forEach(d -> placar.put(d,
                casos.stream().filter(c -> !c.passa(d::calcular)).map(Caso::nome).toList()));
        return placar;
    }
}
