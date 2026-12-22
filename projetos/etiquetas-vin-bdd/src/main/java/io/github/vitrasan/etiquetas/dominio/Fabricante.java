package io.github.vitrasan.etiquetas.dominio;

/** Cada fabricante tem um par de impressoras. A margem compensa a diferença física entre os modelos. */
public enum Fabricante {
    ALFA("IMP_ALFA_1", "IMP_ALFA_2", 18),
    BETA("IMP_BETA_1", "IMP_BETA_2", 0);

    private final String primeira;
    private final String segunda;
    private final int margem;

    Fabricante(String primeira, String segunda, int margem) {
        this.primeira = primeira;
        this.segunda = segunda;
        this.margem = margem;
    }

    /** Etiquetas 1 e 2 saem na primeira impressora; 3 e 4, na segunda. */
    String impressoraDa(int numero) {
        return numero <= 2 ? primeira : segunda;
    }

    int margem() {
        return margem;
    }
}
