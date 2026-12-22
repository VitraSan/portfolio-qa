package io.github.vitrasan.integracao.dominio;

import io.github.vitrasan.integracao.dominio.Recusa.Tipo;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Correção manual de um registro. Campo vazio fica como está. */
public record Correcao(Optional<BigDecimal> custo, Optional<String> situacaoVeiculo) {

    private static final Set<String> PERMITIDOS = Set.of("custo", "situacao_veiculo");

    /** @throws Recusa se o registro não pode mais mudar ou se a alteração é inválida */
    public static Correcao de(Map<String, Object> alteracoes, StatusIntegracao statusAtual) {
        if (statusAtual == StatusIntegracao.INTEGRADO) {
            throw new Recusa(Tipo.CONFLITO, "Registro já integrado não pode ser alterado");
        }
        if (alteracoes.isEmpty()) {
            throw invalida("Informe ao menos um campo para corrigir");
        }
        List<String> proibidos = alteracoes.keySet().stream().filter(c -> !PERMITIDOS.contains(c)).toList();
        if (!proibidos.isEmpty()) {
            throw invalida("Campos não permitidos: " + String.join(", ", proibidos));
        }
        Optional<BigDecimal> custo = Campos.naoNegativo(alteracoes.get("custo"));
        if (alteracoes.containsKey("custo") && custo.isEmpty()) {
            throw invalida("custo deve ser um número maior ou igual a zero");
        }
        if (custo.isPresent() && !Campos.cabeNoBanco(custo.get())) {
            throw invalida(Campos.CUSTO_GRANDE_DEMAIS);
        }
        Object situacao = alteracoes.get("situacao_veiculo");
        if (alteracoes.containsKey("situacao_veiculo") && !(situacao instanceof String)) {
            throw invalida("situacao_veiculo deve ser texto");
        }
        return new Correcao(custo, Optional.ofNullable((String) situacao).map(String::strip));
    }

    private static Recusa invalida(String mensagem) {
        return new Recusa(Tipo.DADOS_INVALIDOS, mensagem);
    }
}
