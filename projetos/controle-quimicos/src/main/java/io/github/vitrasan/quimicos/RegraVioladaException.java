package io.github.vitrasan.quimicos;

import java.util.List;

/** Pedido recusado por uma regra. A camada web decide o status HTTP a partir do tipo. */
public class RegraVioladaException extends RuntimeException {

    public enum Tipo { DADOS_INVALIDOS, NAO_ENCONTRADO, CONFLITO, SALDO_INSUFICIENTE }

    private final Tipo tipo;
    private final transient List<String> erros;

    public RegraVioladaException(Tipo tipo, List<String> erros) {
        super(String.join(" | ", erros));
        this.tipo = tipo;
        this.erros = List.copyOf(erros);
    }

    public RegraVioladaException(Tipo tipo, String erro) {
        this(tipo, List.of(erro));
    }

    public Tipo tipo() {
        return tipo;
    }

    public List<String> erros() {
        return erros;
    }
}
