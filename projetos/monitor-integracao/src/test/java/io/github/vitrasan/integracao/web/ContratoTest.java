package io.github.vitrasan.integracao.web;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** O verificador de contrato só merece confiança se falhar quando deve. */
@DisplayName("Verificador de contrato")
class ContratoTest {

    private static void falha(int status, String corpo, String metodo, String rota, String mensagem) {
        assertThatExceptionOfType(AssertionError.class)
                .isThrownBy(() -> Contrato.conferir(status, corpo, metodo, rota)).withMessageContaining(mensagem);
    }

    @Test
    @DisplayName("aceita a resposta documentada")
    void aceita() {
        Contrato.conferir(200, "{\"status\":\"ok\"}", "get", "/api/saude");
    }

    @Test
    @DisplayName("reprova campo extra, campo faltando e tipo trocado")
    void reprovaCorpo() {
        falha(200, "{\"status\":\"ok\",\"versao\":1}", "get", "/api/saude", "versao");
        falha(200, "{}", "get", "/api/saude", "status");
        falha(200, "{\"processados\":\"3\",\"integrados\":1,\"erros\":2}", "post", "/api/integracoes/processar", "processados");
    }

    @Test
    @DisplayName("reprova status e rota que não estão no openapi.yaml")
    void reprovaNaoDocumentado() {
        falha(418, "{}", "get", "/api/saude", "não está documentada");
        falha(200, "{}", "get", "/api/outra", "não está documentada");
    }
}
