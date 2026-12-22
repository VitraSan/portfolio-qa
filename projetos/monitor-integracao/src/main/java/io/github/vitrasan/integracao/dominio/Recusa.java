package io.github.vitrasan.integracao.dominio;

import java.util.List;

/** Pedido recusado por uma regra. A camada web decide o status HTTP a partir do tipo. */
public class Recusa extends RuntimeException {

    public enum Tipo { DADOS_INVALIDOS, NAO_AUTORIZADO, NAO_ENCONTRADO, CONFLITO }

    private final Tipo tipo;
    private final transient List<String> erros;

    /** Vários erros de validação, para o usuário corrigir tudo de uma vez. */
    public Recusa(List<String> erros) {
        super(String.join("; ", erros));
        this.tipo = Tipo.DADOS_INVALIDOS;
        this.erros = List.copyOf(erros);
    }

    public Recusa(Tipo tipo, String mensagem) {
        super(mensagem);
        this.tipo = tipo;
        this.erros = List.of();
    }

    public static Recusa naoEncontrada() {
        return new Recusa(Tipo.NAO_ENCONTRADO, "Integração não encontrada");
    }

    public Tipo tipo() {
        return tipo;
    }

    /** Vazia quando a recusa tem uma mensagem só. */
    public List<String> erros() {
        return erros;
    }
}
