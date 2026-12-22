package io.github.vitrasan.miniteste;

import java.util.regex.Pattern;

public final class Verifica {

    @FunctionalInterface
    public interface Acao {
        void executar() throws Exception;
    }

    private Verifica() {
    }

    public static void igual(Object obtido, Object esperado) {
        Diferenca.entre(obtido, esperado).ifPresent(d -> {
            throw new TesteFalhou(d);
        });
    }

    public static void verdadeiro(boolean condicao, String mensagem) {
        if (!condicao) {
            throw new TesteFalhou(mensagem);
        }
    }

    /** Exige que a ação lance uma exceção cuja mensagem contenha o padrão. */
    public static void lanca(Acao acao, String padrao) {
        try {
            acao.executar();
        } catch (Exception e) {
            if (!Pattern.compile(padrao).matcher(String.valueOf(e.getMessage())).find()) {
                throw new TesteFalhou("erro \"%s\" não casa com /%s/".formatted(e.getMessage(), padrao));
            }
            return;
        }
        throw new TesteFalhou("esperava erro, mas a ação terminou normalmente");
    }
}
