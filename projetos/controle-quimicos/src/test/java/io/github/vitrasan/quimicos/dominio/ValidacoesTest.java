package io.github.vitrasan.quimicos.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Validações de entrada")
class ValidacoesTest {

    @Test
    @DisplayName("aceita requisição válida")
    void valida() {
        assertThat(new NovaRequisicao("1", "2.5", "Ana", "Pintura").erros()).isEmpty();
    }

    @Test
    @DisplayName("acumula todos os erros de uma vez")
    void acumula() {
        assertThat(new NovaRequisicao(null, null, null, null).erros()).hasSize(4);
    }

    @ParameterizedTest(name = "produto={0} qtd={1} solicitante={2} setor={3} => {4}")
    @DisplayName("rejeita campo inválido")
    @CsvSource({
        "1,   0,          Ana,      Pintura, Quantidade deve ser maior que zero",
        "1,   -1,         Ana,      Pintura, Quantidade deve ser maior que zero",
        "1,   abc,        Ana,      Pintura, Quantidade deve ser maior que zero",
        "1,   0.0001,     Ana,      Pintura, Quantidade aceita até 9 dígitos inteiros e 3 casas decimais",
        "1,   1e999999,   Ana,      Pintura, Quantidade aceita até 9 dígitos inteiros e 3 casas decimais",
        "1,   2,          '  Jo ',  Pintura, Solicitante deve ter ao menos 3 caracteres",
        "1,   2,          Ana,      '',      Setor é obrigatório",
        "x,   2,          Ana,      Pintura, Produto é obrigatório",
        "1.5, 2,          Ana,      Pintura, Produto é obrigatório",
    })
    void rejeita(String produto, String quantidade, String solicitante, String setor, String mensagem) {
        assertThat(new NovaRequisicao(produto, quantidade, solicitante, setor).erros()).containsExactly(mensagem);
    }

    @Test
    @DisplayName("cancelamento exige requisição pendente e motivo")
    void cancelamento() {
        assertThat(Cancelamento.impedimento(StatusRequisicao.ATENDIDA, "motivo válido")).get().asString().contains("pendentes");
        assertThat(Cancelamento.impedimento(StatusRequisicao.PENDENTE, " abc ")).get().asString().contains("motivo");
        assertThat(Cancelamento.impedimento(StatusRequisicao.PENDENTE, null)).get().asString().contains("motivo");
        assertThat(Cancelamento.impedimento(StatusRequisicao.PENDENTE, "Pedido duplicado")).isEmpty();
    }
}
