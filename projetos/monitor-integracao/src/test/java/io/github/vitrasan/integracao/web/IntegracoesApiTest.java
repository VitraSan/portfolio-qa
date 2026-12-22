package io.github.vitrasan.integracao.web;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;

import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Cada teste começa com a fila vazia, em 10/03/2026 20:00 UTC. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "monitor.api-key=" + IntegracoesApiTest.CHAVE)
@DisplayName("API de integração")
class IntegracoesApiTest {

    static final String CHAVE = "chave-de-teste";
    private static final String BASE = "/api/integracoes";
    private static final String POR_ID = BASE + "/{id}";

    @TestConfiguration
    static class Relogio {
        @Bean
        @Primary
        Clock relogioParado() {
            return Clock.fixed(Instant.parse("2026-03-10T20:00:00Z"), ZoneId.of("America/Sao_Paulo"));
        }
    }

    @LocalServerPort
    private int porta;
    @Autowired
    private JdbcClient jdbc;

    private int sequencia;

    @BeforeEach
    void filaVazia() {
        jdbc.sql("TRUNCATE TABLE integracoes RESTART IDENTITY").update();
    }

    private Map<String, Object> apontamento(Map<String, Object> alteracoes) {
        sequencia++;
        Map<String, Object> dados = new HashMap<>(Map.of(
                "ordem", "OP%06d".formatted(sequencia),
                "vin", "9BWZZZ377VT%06d".formatted(sequencia),
                "modelo", "SUV-M",
                "quantidade", 1,
                "custo", 85230.5,
                "situacao_veiculo", "PRODUZIDO",
                "data_producao", "2026-03-10",
                "hora_producao", "19:25"));
        dados.putAll(alteracoes);
        return dados;
    }

    private RequestSpecification semChave() {
        return given().port(porta).contentType(ContentType.JSON);
    }

    private RequestSpecification http() {
        return semChave().header("x-api-key", CHAVE);
    }

    private Response criar(Map<String, Object> corpo) {
        return http().body(corpo).post(BASE);
    }

    private long idDeNovo(Map<String, Object> alteracoes) {
        return criar(apontamento(alteracoes)).then().statusCode(201).extract().jsonPath().getLong("id");
    }

    private Response listar(String query) {
        return http().get(BASE + query);
    }

    private JsonPath buscar(long id) {
        return http().get(POR_ID, id).then().statusCode(200).extract().jsonPath();
    }

    private Response corrigir(long id, Map<String, Object> corpo) {
        return http().body(corpo).patch(POR_ID, id);
    }

    private Response processar() {
        return http().post(BASE + "/processar");
    }

    private Response reprocessar(long id) {
        return http().post(POR_ID + "/reprocessar", id);
    }

    private Response painel() {
        return Contrato.conferir(semChave().get("/api/painel"), "get", "/api/painel");
    }

    @Nested
    @DisplayName("Autenticação")
    class Autenticacao {

        @ParameterizedTest(name = "chave = {0}")
        @NullSource
        @ValueSource(strings = "chave-invalida")
        @DisplayName("retorna 401 sem chave ou com chave errada")
        void naoAutorizado(String chave) {
            RequestSpecification r = chave == null ? semChave() : semChave().header("x-api-key", chave);
            Contrato.conferir(r.get(BASE), "get", BASE).then().statusCode(401);
        }

        @Test
        @DisplayName("não grava nada quando a chave é inválida")
        void naoGrava() {
            semChave().header("x-api-key", "errada").body(apontamento(Map.of())).post(BASE).then().statusCode(401);
            listar("").then().body("total", is(0));
        }

        @Test
        @DisplayName("saúde e painel são públicos")
        void publicos() {
            Contrato.conferir(semChave().get("/api/saude"), "get", "/api/saude").then().statusCode(200);
            painel().then().statusCode(200);
        }
    }

    @Nested
    @DisplayName("POST /api/integracoes")
    class Receber {

        @Test
        @DisplayName("201: grava como PENDENTE e devolve Location")
        void grava() {
            Response r = Contrato.conferir(criar(apontamento(Map.of())), "post", BASE);
            r.then().statusCode(201).header("Location", BASE + "/" + r.jsonPath().getLong("id"));
            JsonPath corpo = r.jsonPath();
            assertThat(corpo.getString("status")).isEqualTo("PENDENTE");
            assertThat(corpo.getInt("tentativas")).isZero();
            assertThat(corpo.getString("motivo_erro")).isNull();
            assertThat(corpo.getString("processado_em")).isNull();
            assertThat(corpo.getString("recebido_em")).isEqualTo("2026-03-10T20:00:00");
        }

        @Test
        @DisplayName("[BUG-001] hora enviada como HHMM é normalizada para HH:MM")
        void normalizaHora() {
            criar(apontamento(Map.of("hora_producao", "0705"))).then().body("hora_producao", is("07:05"));
        }

        @Test
        @DisplayName("400: lista todos os erros de validação")
        void erros() {
            Response r = Contrato.conferir(criar(Map.of()), "post", BASE);
            assertThat(r.statusCode()).isEqualTo(400);
            assertThat(r.jsonPath().getList("erros")).hasSize(7);
        }

        @ParameterizedTest(name = "corpo: {0}")
        @ValueSource(strings = {"{\"ordem\": ", "[]", "\"texto\""})
        @DisplayName("400: JSON malformado não derruba a API")
        void jsonMalformado(String corpo) {
            Contrato.conferir(http().body(corpo).post(BASE), "post", BASE).then().statusCode(400).body("erro", is("JSON inválido"));
        }

        @Test
        @DisplayName("409: mesma ordem e VIN não entram duas vezes (idempotência)")
        void idempotencia() {
            Map<String, Object> corpo = apontamento(Map.of());
            criar(corpo).then().statusCode(201);
            Contrato.conferir(criar(corpo), "post", BASE).then().statusCode(409).body("erro", containsString("(id 1)"));
            listar("").then().body("total", is(1));
        }

        @Test
        @DisplayName("409: envios iguais ao mesmo tempo gravam um só")
        void idempotenciaConcorrente() {
            Map<String, Object> corpo = apontamento(Map.of());
            List<Integer> status = Stream.generate(() -> corpo).limit(8).parallel().map(c -> criar(c).statusCode()).toList();
            assertThat(status).containsOnlyOnce(201).containsOnly(201, 409);
            listar("").then().body("total", is(1));
        }

        @Test
        @DisplayName("texto com SQL é gravado como dado")
        void textoComSql() {
            String modelo = "SUV'; DROP TABLE integracoes;--";
            criar(apontamento(Map.of("modelo", modelo))).then().statusCode(201).body("modelo", is(modelo));
            listar("").then().statusCode(200);
        }
    }

    @Nested
    @DisplayName("GET /api/integracoes")
    class Listar {

        @BeforeEach
        void seisRegistros() {
            for (int i = 0; i < 5; i++) {
                idDeNovo(Map.of());
            }
            idDeNovo(Map.of("modelo", "SEDAN-C", "custo", 0));
        }

        @Test
        @DisplayName("pagina os resultados do mais novo para o mais antigo")
        void pagina() {
            JsonPath r = Contrato.conferir(listar("?limite=4&pagina=2"), "get", BASE).jsonPath();
            assertThat(List.of(r.getInt("pagina"), r.getInt("limite"), r.getInt("total"))).containsExactly(2, 4, 6);
            assertThat(r.getList("dados.id", Long.class)).containsExactly(2L, 1L);
        }

        @Test
        @DisplayName("página além do fim volta vazia, sem erro")
        void alemDoFim() {
            Response r = listar("?pagina=99");
            assertThat(r.statusCode()).isEqualTo(200);
            assertThat(r.jsonPath().getList("dados")).isEmpty();
        }

        @Test
        @DisplayName("filtra por modelo e por status (sem diferenciar maiúsculas)")
        void filtra() {
            processar();
            listar("?modelo=SEDAN-C").then().body("total", is(1));
            listar("?status=erro").then().body("total", is(1)).body("dados[0].modelo", is("SEDAN-C"));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"?status=CANCELADO", "?pagina=0", "?limite=101", "?limite=abc"})
        @DisplayName("400 para filtro inválido")
        void filtroInvalido(String query) {
            Contrato.conferir(listar(query), "get", BASE).then().statusCode(400);
        }
    }

    @Nested
    @DisplayName("Processamento pelo ERP")
    class Processar {

        @Test
        @DisplayName("integra os válidos e acumula os motivos dos inválidos")
        void integra() {
            long ok = idDeNovo(Map.of());
            long semCusto = idDeNovo(Map.of("custo", 0));
            long semNada = idDeNovo(Map.of("custo", 0, "situacao_veiculo", ""));

            Response r = Contrato.conferir(processar(), "post", BASE + "/processar");
            assertThat(r.jsonPath().getMap("$")).isEqualTo(Map.of("processados", 3, "integrados", 1, "erros", 2));

            assertThat(buscar(ok).getString("status")).isEqualTo("INTEGRADO");
            assertThat(buscar(semCusto).getString("motivo_erro")).isEqualTo("Custo zerado");
            assertThat(buscar(semNada).getString("motivo_erro")).isEqualTo("Custo zerado; Situação do veículo não informada");
        }

        @Test
        @DisplayName("processar de novo não mexe em quem já foi processado")
        void repetir() {
            idDeNovo(Map.of());
            processar();
            assertThat(processar().jsonPath().getMap("$")).isEqualTo(Map.of("processados", 0, "integrados", 0, "erros", 0));
        }
    }

    @Nested
    @DisplayName("Correção e reprocessamento")
    class Corrigir {

        @Test
        @DisplayName("fluxo completo: erro → corrigir → reprocessar → integrado")
        void fluxoCompleto() {
            long id = idDeNovo(Map.of("custo", 0));
            processar();

            Contrato.conferir(corrigir(id, Map.of("custo", 79000)), "patch", POR_ID).then().statusCode(200).body("custo", is(79000));

            JsonPath devolvido = Contrato.conferir(reprocessar(id), "post", POR_ID + "/reprocessar").jsonPath();
            assertThat(devolvido.getString("status")).isEqualTo("PENDENTE");
            assertThat(devolvido.getString("motivo_erro")).isNull();

            processar();
            assertThat(buscar(id).getString("status")).isEqualTo("INTEGRADO");
            assertThat(buscar(id).getInt("tentativas")).isEqualTo(2);
        }

        @Test
        @DisplayName("409 ao corrigir registro já integrado")
        void jaIntegrado() {
            long id = idDeNovo(Map.of());
            processar();
            Contrato.conferir(corrigir(id, Map.of("custo", 1)), "patch", POR_ID).then().statusCode(409);
        }

        @Test
        @DisplayName("400 ao tentar corrigir campo não permitido")
        void campoNaoPermitido() {
            long id = idDeNovo(Map.of());
            Contrato.conferir(corrigir(id, Map.of("vin", "LVVDB11B0ME000001")), "patch", POR_ID).then().statusCode(400);
        }

        @Test
        @DisplayName("409 ao reprocessar registro que não está com erro")
        void semErro() {
            long id = idDeNovo(Map.of());
            Contrato.conferir(reprocessar(id), "post", POR_ID + "/reprocessar").then().statusCode(409);
        }

        static Stream<Arguments> operacoesPorId() {
            return Arrays.stream(new String[][] {{"get", POR_ID}, {"patch", POR_ID}, {"post", POR_ID + "/reprocessar"}})
                    .flatMap(o -> Stream.of("999", "abc").map(id -> Arguments.of(o[0], o[1], id)));
        }

        @ParameterizedTest(name = "{0} {1} com id {2}")
        @MethodSource("operacoesPorId")
        @DisplayName("404 para id inexistente")
        void inexistente(String metodo, String rota, String id) {
            Response r = http().body(Map.of("custo", 1)).request(metodo.toUpperCase(), rota, id);
            Contrato.conferir(r, metodo, rota).then().statusCode(404);
        }
    }

    @Nested
    @DisplayName("GET /api/painel")
    class NoPainel {

        @Test
        @DisplayName("painel vazio")
        void vazio() {
            JsonPath p = painel().jsonPath();
            assertThat(p.getMap("totais")).isEqualTo(Map.of("PENDENTE", 0, "INTEGRADO", 0, "ERRO", 0));
            assertThat(p.getList("erros_por_motivo")).isEmpty();
            assertThat(p.getMap("ultima_integracao")).isNull();
        }

        @Test
        @DisplayName("totaliza por status e por motivo de erro")
        void totaliza() {
            idDeNovo(Map.of());
            idDeNovo(Map.of("custo", 0));
            idDeNovo(Map.of("custo", 0, "situacao_veiculo", ""));
            processar();
            idDeNovo(Map.of());

            JsonPath p = painel().jsonPath();
            assertThat(p.getMap("totais")).isEqualTo(Map.of("PENDENTE", 1, "INTEGRADO", 1, "ERRO", 2));
            assertThat(p.<Object>getList("erros_por_motivo")).containsExactly(
                    Map.of("motivo", "Custo zerado", "quantidade", 2),
                    Map.of("motivo", "Situação do veículo não informada", "quantidade", 1));
        }

        @Test
        @DisplayName("[BUG-001] última integração exibe a hora correta, venha ela como HH:MM ou HHMM")
        void ultimaIntegracao() {
            idDeNovo(Map.of("hora_producao", "1810"));
            long ultimo = idDeNovo(Map.of("hora_producao", "19:25"));
            processar();
            assertThat(painel().jsonPath().getMap("ultima_integracao")).isEqualTo(
                    Map.of("vin", buscar(ultimo).getString("vin"), "modelo", "SUV-M", "data", "2026-03-10", "hora", "19:25"));
        }
    }

    @Nested
    @DisplayName("Documentação")
    class Documentacao {

        @Test
        @DisplayName("publica o openapi.yaml e a interface do Swagger")
        void publica() {
            assertThat(semChave().get("/openapi.yaml").then().statusCode(200).extract().asString()).contains("openapi: 3.1.0");
            assertThat(semChave().get("/docs").then().statusCode(200).extract().asString()).contains("swagger-ui");
            // Lê o corpo inteiro: uma resposta grande abandonada no meio segura o encerramento do servidor por 30 s
            assertThat(semChave().get("/webjars/swagger-ui/swagger-ui-bundle.js").then().statusCode(200).extract().asByteArray()).isNotEmpty();
        }

        @Test
        @DisplayName("rota inexistente devolve 404 em JSON")
        void rotaInexistente() {
            Response r = semChave().get("/api/nao-existe");
            assertThat(r.statusCode()).isEqualTo(404);
            assertThat(r.jsonPath().getMap("$")).isEqualTo(Map.of("erro", "Rota não encontrada"));
        }
    }
}
