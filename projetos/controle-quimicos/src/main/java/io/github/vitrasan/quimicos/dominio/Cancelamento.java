package io.github.vitrasan.quimicos.dominio;

import java.util.Optional;

public final class Cancelamento {

    private static final int TAMANHO_MINIMO_MOTIVO = 5;

    private Cancelamento() {
    }

    /** Motivo pelo qual a requisição não pode ser cancelada, se houver. */
    public static Optional<String> impedimento(StatusRequisicao status, String motivo) {
        if (status != StatusRequisicao.PENDENTE) {
            return Optional.of("Só é possível cancelar requisições pendentes (status atual: %s)".formatted(status));
        }
        if (motivo == null || motivo.strip().length() < TAMANHO_MINIMO_MOTIVO) {
            return Optional.of("Informe o motivo do cancelamento (mínimo %d caracteres)".formatted(TAMANHO_MINIMO_MOTIVO));
        }
        return Optional.empty();
    }
}
