package io.github.vitrasan.etiquetas.camada.api;

import static io.restassured.RestAssured.given;

import io.cucumber.java.Before;
import io.github.vitrasan.etiquetas.EtiquetasApplication;
import io.github.vitrasan.etiquetas.dominio.SistemaEtiquetas;
import io.github.vitrasan.etiquetas.passos.Driver;
import io.github.vitrasan.etiquetas.passos.Mundo;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;

/** Só entra no glue da suíte de API. O servidor sobe uma vez e atende todos os cenários. */
public class CamadaApi {

    private static volatile SistemaEtiquetas doCenarioAtual;

    /** Proxy: cada chamada do controller vai para o sistema do cenário que está rodando. */
    @Configuration
    static class SistemaPorCenario {
        @Bean
        @Primary
        @Scope(scopeName = ConfigurableBeanFactory.SCOPE_PROTOTYPE, proxyMode = ScopedProxyMode.TARGET_CLASS)
        SistemaEtiquetas sistemaDoCenario() {
            return doCenarioAtual;
        }
    }

    private static final class Servidor {
        static final int PORTA = new SpringApplicationBuilder(EtiquetasApplication.class, SistemaPorCenario.class)
                .run("--server.port=0", "--etiquetas.exemplo=false")
                .getEnvironment().getRequiredProperty("local.server.port", Integer.class);
    }

    private final Mundo mundo;

    public CamadaApi(Mundo mundo) {
        this.mundo = mundo;
    }

    @Before
    public void escolherDriver() {
        doCenarioAtual = mundo.sistema();
        mundo.usar(new DriverApi(Servidor.PORTA));
    }

    private record DriverApi(int porta) implements Driver {

        private RequestSpecification http(String usuario) {
            RequestSpecification r = given().port(porta).contentType(ContentType.JSON);
            return usuario == null ? r : r.header("x-usuario", usuario);
        }

        private Resposta enviar(String rota, String usuario, Map<String, Object> corpo) {
            return ler(http(usuario).body(corpo).post(rota));
        }

        private static Resposta ler(Response r) {
            r.then().contentType(ContentType.JSON);
            return new Resposta(r.statusCode() / 100 == 2, r.jsonPath());
        }

        @Override
        public Resposta cadastrarVeiculo(String vin, String modelo, int anoModelo) {
            return enviar("/api/veiculos", null, Map.of("vin", vin, "modelo", modelo, "anoModelo", anoModelo));
        }

        @Override
        public Resposta consultarVeiculo(String vin) {
            return ler(http(null).get("/api/veiculos/{vin}", vin));
        }

        @Override
        public Resposta historico(String vin) {
            return ler(http(null).get("/api/veiculos/{vin}/historico", vin));
        }

        @Override
        public Resposta imprimir(String vin, String usuario) {
            return enviar("/api/impressoes", usuario, Map.of("vin", vin));
        }

        @Override
        public Resposta reimprimir(String vin, String usuario, String motivo, List<Integer> etiquetas) {
            Map<String, Object> corpo = new HashMap<>(Map.of("vin", vin, "motivo", motivo));
            if (etiquetas != null) {
                corpo.put("etiquetas", etiquetas);
            }
            return enviar("/api/reimpressoes", usuario, corpo);
        }

        @Override
        public Resposta liberar(String vin, String usuario, String motivo) {
            return enviar("/api/liberacoes", usuario, Map.of("vin", vin, "motivo", motivo));
        }

        @Override
        public Resposta registrarContagem(BigDecimal quantidade, String usuario) {
            return enviar("/api/estoque/reset", usuario, Map.of("quantidade", quantidade));
        }

        @Override
        public Resposta estoque() {
            return ler(http(null).get("/api/estoque"));
        }
    }
}
