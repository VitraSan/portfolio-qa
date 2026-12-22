package io.github.vitrasan.quimicos.web;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;

import io.github.vitrasan.quimicos.MassaDeDados;
import io.github.vitrasan.quimicos.RelogioDeTeste;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

/** Cada teste começa com o banco no estado inicial, em 10/03/2026 08:00 UTC. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@DisplayName("API de requisições")
class RequisicoesApiTest {

    @TestConfiguration
    static class Relogio {
        @Bean
        @Primary
        RelogioDeTeste relogioDeTeste() {
            return new RelogioDeTeste();
        }
    }

    @LocalServerPort
    private int porta;
    @Autowired
    private RelogioDeTeste relogio;
    @Autowired
    private MassaDeDados massa;
    @Autowired
    private JdbcClient jdbc;
    @Autowired
    private TransactionTemplate transacao;

    @BeforeEach
    void estadoInicial() {
        relogio.reiniciar();
        massa.recarregar();
    }

    private RequestSpecification http() {
        return given().port(porta).contentType(ContentType.JSON);
    }

    private ValidatableResponse abrir(Map<String, Object> alteracoes) {
        Map<String, Object> dados = new HashMap<>(
                Map.of("produto_id", 1, "quantidade", 5, "solicitante", "Ana Souza", "setor", "Pintura"));
        dados.putAll(alteracoes);
        return http().body(dados).post("/api/requisicoes").then();
    }

    private int idDeNova() {
        return abrir(Map.of()).statusCode(201).extract().path("id");
    }

    private ValidatableResponse cancelar(int id, String motivo) {
        return http().body(Map.of("motivo", motivo)).post("/api/requisicoes/{id}/cancelar", id).then();
    }

    private ValidatableResponse entregar(Map<String, Object> alteracoes) {
        Map<String, Object> dados = new HashMap<>(Map.of("produto_id", 1, "lote", "L-DES-02", "quantidade", 5));
        dados.putAll(alteracoes);
        return http().body(dados).post("/api/erp/movimentacoes").then();
    }

    private String statusDe(int id) {
        return http().get("/api/requisicoes/{id}", id).then().statusCode(200).extract().path("status");
    }

    @Test
    @DisplayName("lista produtos com saldo disponível desconsiderando lotes vencidos")
    void produtos() {
        http().get("/api/produtos").then().statusCode(200)
                .body("[0].codigo", is("QM-0001"))
                .body("[0].saldo_disponivel", is(75)) // 15 + 60 (o lote vencido de 20 fica de fora)
                .body("[0].lotes.status_validade", contains("VENCIDO", "A_VENCER", "OK"));
    }

    @Nested
    @DisplayName("abertura")
    class Abertura {

        @Test
        @DisplayName("abre a requisição como PENDENTE e sugere lotes por FEFO")
        void abre() {
            abrir(Map.of("quantidade", 20)).statusCode(201)
                    .body("status", is("PENDENTE"))
                    .body("quantidade", is(20))
                    .body("solicitante", is("Ana Souza"))
                    .body("criada_em", is("2026-03-10T08:00:00"))
                    .body("sugestao_fefo.lote", contains("L-DES-02", "L-DES-03"))
                    .body("sugestao_fefo.quantidade", contains(15, 5));
        }

        @Test
        @DisplayName("retorna 400 com a lista de erros de validação")
        void erros() {
            http().body("{}").post("/api/requisicoes").then().statusCode(400).body("erros", hasSize(4));
        }

        @Test
        @DisplayName("retorna 404 para produto inexistente")
        void produtoInexistente() {
            abrir(Map.of("produto_id", 999)).statusCode(404);
        }

        @Test
        @DisplayName("retorna 422 quando o saldo válido não cobre o pedido")
        void saldoInsuficiente() {
            abrir(Map.of("quantidade", 76)).statusCode(422).body("erros[0]", containsString("faltam 1 L"));
        }

        @Test
        @DisplayName("bloqueia produto que só tem lote vencido")
        void soVencido() {
            abrir(Map.of("produto_id", 5, "quantidade", 1)).statusCode(422);
        }

        @Test
        @DisplayName("lote que vence hoje vale até o fim do dia no fuso da fábrica")
        void fusoDaFabrica() {
            // L-DES-02 vence em 20/03. 21/03 01:30 UTC ainda é 20/03 22:30 em São Paulo.
            relogio.avancarMinutos((10 * 24 + 17) * 60 + 30);
            abrir(Map.of("quantidade", 75)).statusCode(201).body("sugestao_fefo[0].lote", is("L-DES-02"));
            relogio.avancarMinutos(120);
            abrir(Map.of("quantidade", 75)).statusCode(422);
        }

        @Test
        @DisplayName("retorna 400 para JSON malformado")
        void jsonMalformado() {
            http().body("{\"quebrado\":").post("/api/requisicoes").then().statusCode(400).body("erro", is("JSON inválido"));
        }

        @Test
        @DisplayName("trata texto com HTML/SQL como dado, sem quebrar a consulta")
        void textoMalicioso() {
            String nome = "Robert'); DROP TABLE requisicoes;-- <script>";
            abrir(Map.of("solicitante", nome)).statusCode(201).body("solicitante", equalTo(nome));
            http().get("/api/requisicoes").then().statusCode(200).body("$", hasSize(1));
        }
    }

    @Nested
    @DisplayName("cancelamento")
    class Cancelamentos {

        @Test
        @DisplayName("cancela requisição pendente registrando o motivo")
        void cancela() {
            cancelar(idDeNova(), "Pedido em duplicidade").statusCode(200)
                    .body("status", is("CANCELADA"))
                    .body("motivo_cancelamento", is("Pedido em duplicidade"))
                    .body("cancelada_em", is("2026-03-10T08:00:00"));
        }

        @Test
        @DisplayName("exige motivo")
        void exigeMotivo() {
            int id = idDeNova();
            cancelar(id, "").statusCode(409);
            assertThat(statusDe(id)).isEqualTo("PENDENTE");
        }

        @Test
        @DisplayName("não cancela duas vezes")
        void duasVezes() {
            int id = idDeNova();
            cancelar(id, "Primeira vez").statusCode(200);
            cancelar(id, "Segunda vez").statusCode(409);
        }

        @Test
        @DisplayName("retorna 404 para requisição inexistente")
        void inexistente() {
            cancelar(999_999, "Não existe").statusCode(404);
        }
    }

    @Nested
    @DisplayName("fechamento automático (integração com o ERP simulado)")
    class Fechamento {

        @Test
        @DisplayName("entrega para PRD após a abertura fecha a requisição")
        void fecha() {
            int id = idDeNova();
            relogio.avancarMinutos(30);
            entregar(Map.of()).statusCode(201).body("fechadas", contains(id));
            http().get("/api/requisicoes/{id}", id).then()
                    .body("status", is("ATENDIDA"))
                    .body("atendida_em", is("2026-03-10T08:30:00"));
        }

        @Test
        @DisplayName("a entrega baixa o saldo do lote")
        void baixaSaldo() {
            entregar(Map.of("quantidade", 4)).statusCode(201);
            http().get("/api/produtos").then().body("[0].lotes.find { it.lote == 'L-DES-02' }.saldo", is(11));
        }

        @Test
        @DisplayName("[BUG-001] transferência que não vai para PRD não fecha a requisição")
        void bug001() {
            int id = idDeNova();
            relogio.avancarMinutos(10);
            entregar(Map.of("local_destino", "QUI-2")).statusCode(201).body("fechadas", empty());
            assertThat(statusDe(id)).isEqualTo("PENDENTE");
        }

        @Test
        @DisplayName("[BUG-002] entrega feita antes da abertura não fecha requisição nova")
        void bug002() {
            entregar(Map.of()).statusCode(201);
            relogio.avancarMinutos(60);
            int id = idDeNova();
            http().get("/api/requisicoes?status=PENDENTE").then().statusCode(200).body("id", hasItem(id));
        }

        @Test
        @DisplayName("[BUG-003] entrega já usada não fecha outra requisição na consulta seguinte")
        void bug003() {
            int primeira = idDeNova();
            int segunda = idDeNova();
            relogio.avancarMinutos(10);
            entregar(Map.of()).statusCode(201).body("fechadas", contains(primeira));
            http().get("/api/requisicoes").then().statusCode(200); // cada consulta roda o fechamento de novo
            http().post("/api/auto-fechamento").then().statusCode(200).body("fechadas", empty());
            assertThat(statusDe(segunda)).isEqualTo("PENDENTE");
            entregar(Map.of()).statusCode(201).body("fechadas", contains(segunda));
        }

        @Test
        @DisplayName("requisição cancelada não volta a ser atendida")
        void cancelada() {
            int id = idDeNova();
            cancelar(id, "Linha parada").statusCode(200);
            relogio.avancarMinutos(10);
            entregar(Map.of()).statusCode(201);
            assertThat(statusDe(id)).isEqualTo("CANCELADA");
        }

        @Test
        @DisplayName("não permite entregar mais do que o saldo do lote")
        void acimaDoSaldo() {
            entregar(Map.of("quantidade", 16)).statusCode(422);
            http().get("/api/produtos").then().body("[0].lotes.find { it.lote == 'L-DES-02' }.saldo", is(15));
        }

        @Test
        @DisplayName("recusa entrega de lote inexistente ou com quantidade inválida")
        void entregaInvalida() {
            entregar(Map.of("lote", "NAO-EXISTE")).statusCode(404);
            entregar(Map.of("quantidade", "abc")).statusCode(400);
        }
    }

    @Test
    @DisplayName("filtra por status, sem diferenciar maiúsculas")
    void filtro() {
        int cancelada = idDeNova();
        idDeNova();
        cancelar(cancelada, "Teste de filtro").statusCode(200);
        http().get("/api/requisicoes?status=cancelada").then().statusCode(200).body("id", contains(cancelada));
    }

    @Test
    @DisplayName("[BUG-005] consultar a lista não espera por requisição que ninguém pode fechar")
    void consultaSemFila() {
        int id = idDeNova();
        transacao.executeWithoutResult(t -> {
            jdbc.sql("SELECT id FROM requisicoes WHERE id = ? FOR UPDATE").param(id).query(Integer.class).single();
            assertThat(CompletableFuture.supplyAsync(() -> http().get("/api/requisicoes").statusCode()))
                    .succeedsWithin(Duration.ofSeconds(5)).isEqualTo(200);
        });
    }

    @Test
    @DisplayName("[BUG-004] a lista vem em páginas, sem repetir nem pular requisição")
    void paginas() {
        jdbc.sql("""
                INSERT INTO requisicoes (produto_id, quantidade, solicitante, setor, status, criada_em)
                SELECT 1, 1, 'Histórico', 'Pintura', CASE WHEN MOD(x, 2) = 0 THEN 'CANCELADA' ELSE 'PENDENTE' END, TIMESTAMP '2026-01-01 00:00:00'
                  FROM SYSTEM_RANGE(1, 250)""").update();
        List<Integer> esperados = jdbc.sql("SELECT id FROM requisicoes ORDER BY id DESC").query(Integer.class).list();
        List<Integer> recebidos = new ArrayList<>();
        for (int tamanho : new int[] {100, 100, 50, 0}) {
            String antesDe = recebidos.isEmpty() ? "" : "?antes_de=" + recebidos.getLast();
            List<Integer> pagina = http().get("/api/requisicoes" + antesDe).then().statusCode(200).body("$", hasSize(tamanho)).extract().path("id");
            recebidos.addAll(pagina);
        }
        assertThat(recebidos).isEqualTo(esperados);
        http().get("/api/requisicoes?status=PENDENTE").then().body("$", hasSize(100)).body("status", everyItem(is("PENDENTE")));
        http().get("/api/requisicoes?antes_de=abc").then().statusCode(400);
    }
}
