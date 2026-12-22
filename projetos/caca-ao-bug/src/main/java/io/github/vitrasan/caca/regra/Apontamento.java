package io.github.vitrasan.caca.regra;

import java.time.LocalDate;
import java.time.LocalTime;

/** O que o operador informa ao fim do trabalho. {@code meta} é em peças por hora. */
public record Apontamento(LocalDate data, LocalTime inicio, LocalTime fim, int boas, int refugo, int meta) { }
