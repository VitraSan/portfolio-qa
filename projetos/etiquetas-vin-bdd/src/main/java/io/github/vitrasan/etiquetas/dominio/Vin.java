package io.github.vitrasan.etiquetas.dominio;

import com.fasterxml.jackson.annotation.JsonValue;
import io.github.vitrasan.etiquetas.dominio.ErroNegocio.Codigo;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * VIN (Vehicle Identification Number): 17 letras e números, sem I, O e Q para não confundir com 1 e 0.
 * Um {@code Vin} só existe se for válido, e já nasce normalizado.
 */
public record Vin(@JsonValue String valor) {

    private static final int TAMANHO = 17;
    private static final Pattern PROIBIDAS = Pattern.compile("[IOQ]");
    private static final Pattern FORMATO = Pattern.compile("[A-Z0-9]+");

    public Vin {
        // O leitor e a coluna CHAR(30) mandavam espaços e minúsculas, e o mesmo VIN virava dois (BUG-001)
        valor = valor == null ? "" : valor.strip().toUpperCase(Locale.ROOT);
        if (valor.isEmpty()) {
            throw invalido("VIN não informado");
        }
        if (valor.length() != TAMANHO) {
            throw invalido("VIN deve ter 17 caracteres");
        }
        if (PROIBIDAS.matcher(valor).find()) {
            throw invalido("VIN não pode conter as letras I, O ou Q");
        }
        if (!FORMATO.matcher(valor).matches()) {
            throw invalido("VIN contém caracteres inválidos");
        }
    }

    /** O 4º caractere identifica a linha do fabricante. */
    public Fabricante fabricante() {
        return valor.charAt(3) == 'B' ? Fabricante.ALFA : Fabricante.BETA;
    }

    @Override
    public String toString() {
        return valor;
    }

    private static ErroNegocio invalido(String motivo) {
        return new ErroNegocio(Codigo.VIN_INVALIDO, motivo);
    }
}
