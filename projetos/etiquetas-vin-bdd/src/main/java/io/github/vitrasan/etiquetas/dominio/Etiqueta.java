package io.github.vitrasan.etiquetas.dominio;

public record Etiqueta(int numero, Tipo tipo, String impressora, int margem, Conteudo conteudo) {

    /** Na ordem dos números: a etiqueta 1 é a do vidro dianteiro. */
    public enum Tipo { VIDRO_DIANTEIRO, VIDRO_TRASEIRO, COLUNA_B, COMPARTIMENTO_MOTOR }

    public record Conteudo(Vin vin, String modelo, int anoModelo) { }

    static final int POR_VEICULO = Tipo.values().length;

    static Etiqueta de(Veiculo v, int numero) {
        return new Etiqueta(numero, Tipo.values()[numero - 1], v.fabricante().impressoraDa(numero), v.fabricante().margem(),
                new Conteudo(v.vin(), v.modelo(), v.anoModelo()));
    }
}
