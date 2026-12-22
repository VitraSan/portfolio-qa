package io.github.vitrasan.quimicos.dominio;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Dados como chegam da tela, ainda em texto, para que todos os erros sejam apontados de uma vez. */
public record NovaRequisicao(String produtoId, String quantidade, String solicitante, String setor) {

    static final int CASAS_DECIMAIS = 3;
    static final int DIGITOS_INTEIROS = 9;

    public List<String> erros() {
        List<String> erros = new ArrayList<>();
        if (numero(produtoId).filter(n -> n.signum() > 0 && inteiro(n)).isEmpty()) {
            erros.add("Produto é obrigatório");
        }
        Optional<BigDecimal> qtd = numero(quantidade);
        if (qtd.filter(n -> n.signum() > 0).isEmpty()) {
            erros.add("Quantidade deve ser maior que zero");
        } else if (!cabeNoBanco(qtd.get())) {
            erros.add("Quantidade aceita até %d dígitos inteiros e %d casas decimais".formatted(DIGITOS_INTEIROS, CASAS_DECIMAIS));
        }
        if (solicitante == null || solicitante.strip().length() < 3) {
            erros.add("Solicitante deve ter ao menos 3 caracteres");
        }
        if (setor == null || setor.isBlank()) {
            erros.add("Setor é obrigatório");
        }
        return erros;
    }

    public long idDoProduto() {
        return numero(produtoId).orElseThrow().longValue();
    }

    public BigDecimal quantidadePedida() {
        return numero(quantidade).orElseThrow();
    }

    /** Vazio quando o texto não é número. Também usado para a quantidade que vem do ERP. */
    public static Optional<BigDecimal> numero(String texto) {
        try {
            return Optional.ofNullable(texto).map(String::strip).map(BigDecimal::new);
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** Sem isso o banco arredondaria a quantidade em silêncio. Não expande o número: "1e999999" é só um expoente. */
    public static boolean cabeNoBanco(BigDecimal n) {
        BigDecimal enxuto = n.stripTrailingZeros();
        return enxuto.scale() <= CASAS_DECIMAIS && enxuto.precision() - enxuto.scale() <= DIGITOS_INTEIROS;
    }

    private static boolean inteiro(BigDecimal n) {
        return n.stripTrailingZeros().scale() <= 0 && n.precision() - n.scale() <= 18;
    }
}
