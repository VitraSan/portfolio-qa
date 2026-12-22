package io.github.vitrasan.caca.regra;

import io.github.vitrasan.caca.regra.Resultado.Situacao;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * ATENÇÃO, SPOILER: os 12 defeitos do jogo. Jogue antes de ler.
 *
 * <p>Cada um troca um único passo da {@link Regra}. A ordem não segue a da especificação, para o número não ser pista.
 */
public enum Defeito {

    D01("Refugo dividido pelas peças boas, e não pelo total", "Conferir a conta com um valor calculado à mão",
            "Refaça na calculadora um número que a tela mostra.", new Regra() {
        @Override
        BigDecimal refugoPorCento(int boas, int refugo) {
            return boas == 0 ? super.refugoPorCento(boas, refugo)
                    : BigDecimal.valueOf(refugo * 100L).divide(BigDecimal.valueOf(boas), 1, RoundingMode.HALF_UP);
        }
    }),
    D02("Quem começa às 14:00 em ponto cai no 1º turno", "Valor limite",
            "O que acontece exatamente na troca?", new Regra() {
        @Override
        int turno(LocalTime inicio) {
            return inicio.equals(INICIO_2) ? 1 : super.turno(inicio);
        }
    }),
    D03("A madrugada conta para o próprio dia, e não para o anterior", "Partição de equivalência",
            "Cada turno é um caso diferente. Você testou os três, por inteiro?", new Regra() {
        @Override
        LocalDate dia(LocalDate data, LocalTime inicio) {
            return data;
        }
    }),
    D04("Apontamento de exatas 8 horas é recusado", "Valor limite",
            "\"Até\" inclui ou não inclui?", new Regra() {
        @Override
        boolean passaDoMaximo(int minutos) {
            return minutos >= MAXIMO;
        }
    }),
    D05("Refugo negativo é aceito", "Entrada inválida, um campo por vez",
            "Uma validação que funciona num campo pode ter sido esquecida em outro.", new Regra() {
        @Override
        boolean quantidadeInvalida(Apontamento a) {
            return a.boas() < 0 || a.meta() < 0;
        }
    }),
    D06("Trabalho que passa da meia-noite tem a duração errada", "Partição de equivalência",
            "E se o fim for menor que o início?", new Regra() {
        @Override
        int minutos(LocalTime inicio, LocalTime fim) {
            return Math.abs(minutoDoDia(fim) - minutoDoDia(inicio));
        }
    }),
    D07("Peças esperadas arredondadas para baixo", "Valor que não dá conta exata",
            "Números redondos escondem defeitos.", new Regra() {
        @Override
        int pecasEsperadas(int meta, int minutos) {
            return Math.toIntExact((long) meta * minutos / 60);
        }
    }),
    D08("Situação decidida pela porcentagem já arredondada", "Valor limite, logo depois do limite",
            "Chegue bem perto de um limite de refugo, com muitas peças.", new Regra() {
        @Override
        Situacao situacao(int boas, int refugo) {
            BigDecimal p = refugoPorCento(boas, refugo);
            if (p.compareTo(BigDecimal.valueOf(2)) <= 0) {
                return Situacao.OK;
            }
            return p.compareTo(BigDecimal.valueOf(5)) <= 0 ? Situacao.ATENCAO : Situacao.PARAR;
        }
    }),
    D09("Sem nenhuma peça, manda parar a linha", "Caso vazio",
            "Teste com nada.", new Regra() {
        @Override
        Situacao situacao(int boas, int refugo) {
            return boas + (long) refugo == 0 ? Situacao.PARAR : super.situacao(boas, refugo);
        }
    }),
    D10("No dia 1º, a madrugada não volta para o mês anterior", "Combinação de duas condições",
            "Um caso que já funciona pode falhar em certas datas.", new Regra() {
        @Override
        LocalDate dia(LocalDate data, LocalTime inicio) {
            return data.getDayOfMonth() == 1 ? data : super.dia(data, inicio);
        }
    }),
    D11("Refugo de exatos 2% aparece como atenção", "Valor limite",
            "São dois limites de refugo. Confira cada um no valor exato.", new Regra() {
        @Override
        Situacao situacao(int boas, int refugo) {
            Situacao s = super.situacao(boas, refugo);
            return s == Situacao.OK && refugo > 0 && refugo * 100L == 2 * ((long) boas + refugo) ? Situacao.ATENCAO : s;
        }
    }),
    D12("Peças esperadas ignoram os minutos quebrados", "Valor que não dá conta exata",
            "Nem todo trabalho dura horas cheias.", new Regra() {
        @Override
        int pecasEsperadas(int meta, int minutos) {
            return minutos < 60 ? super.pecasEsperadas(meta, minutos) : Math.multiplyExact(meta, minutos / 60);
        }
    });

    private final String descricao;
    private final String tecnica;
    private final String dica;
    private final Regra regra;

    Defeito(String descricao, String tecnica, String dica, Regra regra) {
        this.descricao = descricao;
        this.tecnica = tecnica;
        this.dica = dica;
        this.regra = regra;
    }

    public int numero() {
        return ordinal() + 1;
    }

    public String descricao() {
        return descricao;
    }

    public String tecnica() {
        return tecnica;
    }

    public String dica() {
        return dica;
    }

    public Resultado calcular(Apontamento a) {
        return regra.calcular(a);
    }
}
