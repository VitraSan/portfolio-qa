package io.github.vitrasan.caca.regra;

import io.github.vitrasan.caca.regra.Resultado.Situacao;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * A regra correta do apontamento de produção. Cada passo é um método para que uma versão com defeito troque só um deles
 * (veja {@link Defeito}).
 */
public class Regra {

    static final LocalTime INICIO_1 = LocalTime.of(6, 0);
    static final LocalTime INICIO_2 = LocalTime.of(14, 0);
    static final LocalTime INICIO_3 = LocalTime.of(22, 0);
    static final int MAXIMO = 8 * 60;
    static final int DIA = 24 * 60;

    public final Resultado calcular(Apontamento a) {
        if (quantidadeInvalida(a)) {
            return Resultado.recusado("Quantidades e meta não podem ser negativas");
        }
        int minutos = minutos(a.inicio(), a.fim());
        if (minutos == 0) {
            return Resultado.recusado("O fim deve ser diferente do início");
        }
        if (passaDoMaximo(minutos)) {
            return Resultado.recusado("O apontamento não pode passar de 8 horas");
        }
        int turno = turno(a.inicio());
        return new Resultado(turno, dia(a.data(), a.inicio()), minutos, refugoPorCento(a.boas(), a.refugo()),
                situacao(a.boas(), a.refugo()), pecasEsperadas(a.meta(), minutos), null);
    }

    boolean quantidadeInvalida(Apontamento a) {
        return a.boas() < 0 || a.refugo() < 0 || a.meta() < 0;
    }

    /** Fim menor que o início quer dizer que o trabalho passou da meia-noite. */
    int minutos(LocalTime inicio, LocalTime fim) {
        return Math.floorMod(minutoDoDia(fim) - minutoDoDia(inicio), DIA);
    }

    boolean passaDoMaximo(int minutos) {
        return minutos > MAXIMO;
    }

    int turno(LocalTime inicio) {
        if (inicio.isBefore(INICIO_1) || !inicio.isBefore(INICIO_3)) {
            return 3;
        }
        return inicio.isBefore(INICIO_2) ? 1 : 2;
    }

    /** A madrugada pertence ao turno que começou às 22h do dia anterior. */
    LocalDate dia(LocalDate data, LocalTime inicio) {
        return inicio.isBefore(INICIO_1) ? data.minusDays(1) : data;
    }

    BigDecimal refugoPorCento(int boas, int refugo) {
        long total = (long) boas + refugo;
        return total == 0 ? BigDecimal.ZERO.setScale(1)
                : BigDecimal.valueOf(refugo * 100L).divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP);
    }

    /** Decide com a conta exata, e não com a porcentagem arredondada que aparece na tela. */
    Situacao situacao(int boas, int refugo) {
        long total = (long) boas + refugo;
        if (refugo * 100L <= 2 * total) {
            return Situacao.OK;
        }
        return refugo * 100L <= 5 * total ? Situacao.ATENCAO : Situacao.PARAR;
    }

    /** Peça pela metade não existe: arredonda para cima. */
    int pecasEsperadas(int meta, int minutos) {
        return Math.toIntExact(Math.ceilDiv((long) meta * minutos, 60L));
    }

    static int minutoDoDia(LocalTime hora) {
        return hora.getHour() * 60 + hora.getMinute();
    }
}
