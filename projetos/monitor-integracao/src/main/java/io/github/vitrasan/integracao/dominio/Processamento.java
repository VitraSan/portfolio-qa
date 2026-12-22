package io.github.vitrasan.integracao.dominio;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Regra do ERP ao processar um apontamento pendente.
 *
 * @param motivos por que não integrou; todos de uma vez, para o usuário corrigir tudo. Vazia se integrou.
 */
public record Processamento(List<String> motivos) {

    public static final String CUSTO_ZERO = "Custo zerado";
    public static final String SITUACAO_VAZIA = "Situação do veículo não informada";

    public static Processamento avaliar(BigDecimal custo, String situacaoVeiculo) {
        List<String> motivos = new ArrayList<>();
        if (custo.signum() <= 0) {
            motivos.add(CUSTO_ZERO);
        }
        if (situacaoVeiculo == null || situacaoVeiculo.isBlank()) {
            motivos.add(SITUACAO_VAZIA);
        }
        return new Processamento(List.copyOf(motivos));
    }

    public StatusIntegracao status() {
        return motivos.isEmpty() ? StatusIntegracao.INTEGRADO : StatusIntegracao.ERRO;
    }
}
