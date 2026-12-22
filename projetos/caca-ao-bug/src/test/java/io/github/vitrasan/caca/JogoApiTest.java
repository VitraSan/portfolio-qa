package io.github.vitrasan.caca;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;

import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class JogoApiTest {

    @LocalServerPort
    private int porta;

    private ValidatableResponse tentar(int versao, Map<String, Object> alteracoes) {
        Map<String, Object> entrada = new HashMap<>(Map.of("data", "2026-03-10", "inicio", "08:00", "fim", "12:00",
                "boas", 100, "refugo", 0, "meta", 30));
        entrada.putAll(alteracoes);
        return given().port(porta).contentType(ContentType.JSON).body(entrada).post("/api/versoes/{n}/tentativas", versao).then();
    }

    @Test
    @DisplayName("entrada que não revela o defeito devolve só a resposta, sem entregar nada")
    void naoRevela() {
        tentar(2, Map.of()).statusCode(200).body("resultado.turno", is(1)).body("achado", nullValue());
    }

    @Test
    @DisplayName("entrada que revela traz o defeito e o resultado esperado")
    void revela() {
        tentar(2, Map.of("inicio", "14:00", "fim", "16:00")).statusCode(200)
                .body("resultado.turno", is(1)).body("achado.esperado.turno", is(2)).body("achado.descricao", containsString("14:00"));
    }

    @Test
    @DisplayName("entrada ilegível, incompleta ou enorme e versão inexistente são recusadas com o motivo")
    void recusas() {
        tentar(1, Map.of("data", "ontem")).statusCode(400).body("detail", containsString("válidos"));
        tentar(1, Map.of("inicio", "")).statusCode(400);
        tentar(1, Map.of("boas", 2_000_000)).statusCode(400).body("detail", containsString("1.000.000"));
        tentar(1, Map.of("data", "+999999999-12-31")).statusCode(400);
        tentar(13, Map.of()).statusCode(404);
        tentar(0, Map.of()).statusCode(404);
    }

    @Test
    @DisplayName("a dica ajuda sem dizer qual é o defeito")
    void dica() {
        given().port(porta).get("/api/versoes/2/dica").then().statusCode(200).body("dica", not(containsString("14:00")));
    }
}
