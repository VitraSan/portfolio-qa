package io.github.vitrasan.carga;

import static io.gatling.javaapi.core.CoreDsl.StringBody;
import static io.gatling.javaapi.core.CoreDsl.constantUsersPerSec;
import static io.gatling.javaapi.core.CoreDsl.exec;
import static io.gatling.javaapi.core.CoreDsl.incrementUsersPerSec;
import static io.gatling.javaapi.core.CoreDsl.jsonPath;
import static io.gatling.javaapi.core.CoreDsl.rampUsersPerSec;
import static io.gatling.javaapi.core.CoreDsl.scenario;
import static io.gatling.javaapi.core.CoreDsl.slo;
import static io.gatling.javaapi.http.HttpDsl.http;
import static io.gatling.javaapi.http.HttpDsl.status;

import io.gatling.javaapi.core.ChainBuilder;
import io.gatling.javaapi.core.OpenInjectionStep;
import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.http.HttpProtocolBuilder;
import java.time.Duration;

/**
 * Quem usa a tela: a maioria consulta a lista e alguns abrem requisição.
 *
 * <p>A chegada é aberta (tantas pessoas por segundo, estejam as anteriores atendidas ou não), como acontece de verdade.
 * Com um número fixo de usuários, o próprio sistema lento reduziria a carga e esconderia o problema.
 */
public class QuimicosSimulation extends Simulation {

    static final String LISTAR = "listar requisições";
    static final String ABRIR = "abrir requisição";

    private final String perfil = System.getProperty("perfil", "fumaca");
    private final double pessoas = Double.parseDouble(System.getProperty("pessoas", "40"));
    private final String alvo = System.getProperty("alvo", "http://localhost:3000");
    private final HttpProtocolBuilder protocolo = http
            .baseUrl(alvo)
            .acceptHeader("application/json").contentTypeHeader("application/json").shareConnections();

    private final ChainBuilder verTela = exec(
            http("listar produtos").get("/api/produtos").check(status().is(200)),
            http(LISTAR).get("/api/requisicoes").check(status().is(200)));

    private final ChainBuilder abrir = exec(
            http(ABRIR).post("/api/requisicoes")
                    .body(StringBody("{\"produto_id\":4,\"quantidade\":1,\"solicitante\":\"Carga\",\"setor\":\"Linha 1\"}"))
                    .check(status().is(201), jsonPath("$.id").saveAs("id")))
            .exitHereIfFailed().exec(
            http("ver requisição").get("/api/requisicoes/#{id}")
                    .check(status().is(200), jsonPath("$.status").is("PENDENTE")));

    private final ScenarioBuilder consulta = scenario("Consulta").exec(verTela);
    private final ScenarioBuilder pedido = scenario("Pedido").exec(verTela).exitHereIfFailed().exec(abrir);

    {
        setUp(consulta.injectOpen(chegada(0.75)), pedido.injectOpen(chegada(0.25)))
                .protocols(protocolo)
                .slos(
                        slo.requests().errorRatio().lt(1.0),
                        slo.request(LISTAR).responseTime().percentile(95).lt(300),
                        slo.request(ABRIR).responseTime().percentile(95).lt(300));
    }

    @Override
    public void before() {
        new Historico(alvo).criar(Integer.getInteger("historico", 0));
    }

    private OpenInjectionStep[] chegada(double parte) {
        return switch (perfil) {
            case "fumaca" -> new OpenInjectionStep[] {constantUsersPerSec(4 * parte).during(Duration.ofSeconds(5))};
            case "carga" -> new OpenInjectionStep[] {
                rampUsersPerSec(1).to(pessoas * parte).during(Duration.ofSeconds(10)),
                constantUsersPerSec(pessoas * parte).during(Duration.ofSeconds(35))};
            case "estresse" -> new OpenInjectionStep[] {
                incrementUsersPerSec(pessoas * parte).times(5).eachLevelLasting(Duration.ofSeconds(8))
                        .startingFrom(pessoas * parte)};
            default -> throw new IllegalArgumentException("perfil deve ser fumaca, carga ou estresse");
        };
    }
}
