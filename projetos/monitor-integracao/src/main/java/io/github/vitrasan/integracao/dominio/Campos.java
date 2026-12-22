package io.github.vitrasan.integracao.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Leitura estrita dos valores do JSON: o texto "1" não vale como número, e vice-versa. */
final class Campos {

    // VIN: 17 caracteres, sem I, O e Q (ISO 3779)
    private static final Pattern VIN = Pattern.compile("[A-HJ-NPR-Z0-9]{17}");
    private static final Pattern ORDEM = Pattern.compile("OP\\d{6}");
    private static final Pattern DATA = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
    private static final int DIGITOS_INTEIROS = 15;
    private static final int CASAS_DECIMAIS = 4;
    static final String CUSTO_GRANDE_DEMAIS =
            "custo aceita até %d dígitos inteiros e %d casas decimais".formatted(DIGITOS_INTEIROS, CASAS_DECIMAIS);

    private static final Pattern HORA = Pattern.compile("(\\d{2}):?(\\d{2})");

    private Campos() {
    }

    static boolean vinValido(Object valor) {
        return valor instanceof String s && VIN.matcher(s).matches();
    }

    static boolean ordemValida(Object valor) {
        return valor instanceof String s && ORDEM.matcher(s).matches();
    }

    static Optional<LocalDate> data(Object valor) {
        if (!(valor instanceof String s) || !DATA.matcher(s).matches()) {
            return Optional.empty();
        }
        try {
            return Optional.of(LocalDate.parse(s));
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
    }

    /** O MES pode enviar "1925" ou "19:25"; as duas formas são aceitas (BUG-001). */
    static Optional<LocalTime> hora(Object valor) {
        Matcher m = HORA.matcher(Objects.toString(valor, "").strip());
        if (!m.matches()) {
            return Optional.empty();
        }
        int hora = Integer.parseInt(m.group(1));
        int minuto = Integer.parseInt(m.group(2));
        return hora > 23 || minuto > 59 ? Optional.empty() : Optional.of(LocalTime.of(hora, minuto));
    }

    static Optional<BigDecimal> naoNegativo(Object valor) {
        return valor instanceof Number n ? Optional.of(new BigDecimal(n.toString())).filter(d -> d.signum() >= 0) : Optional.empty();
    }

    /** Sem isso o banco arredondaria o custo em silêncio. Não expande o número: "1e999999" é só um expoente. */
    static boolean cabeNoBanco(BigDecimal n) {
        BigDecimal enxuto = n.stripTrailingZeros();
        return enxuto.scale() <= CASAS_DECIMAIS && enxuto.precision() - enxuto.scale() <= DIGITOS_INTEIROS;
    }

    static Optional<Integer> inteiroPositivo(Object valor) {
        try {
            return naoNegativo(valor).map(BigDecimal::intValueExact).filter(n -> n > 0);
        } catch (ArithmeticException e) {
            return Optional.empty();
        }
    }
}
