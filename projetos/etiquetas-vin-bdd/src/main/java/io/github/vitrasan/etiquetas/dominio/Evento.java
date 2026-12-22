package io.github.vitrasan.etiquetas.dominio;

import java.time.Instant;

/** @param motivo nulo na impressão normal */
public record Evento(
        long seq, Tipo tipo, Vin vin, Fabricante fabricante, String usuario, int quantidade, String motivo, Instant data) {

    public enum Tipo { IMPRESSAO, REIMPRESSAO, LIBERACAO }
}
