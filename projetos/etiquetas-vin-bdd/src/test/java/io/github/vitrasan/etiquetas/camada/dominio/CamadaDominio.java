package io.github.vitrasan.etiquetas.camada.dominio;

import io.cucumber.java.Before;
import io.github.vitrasan.etiquetas.dominio.ErroNegocio;
import io.github.vitrasan.etiquetas.dominio.SistemaEtiquetas;
import io.github.vitrasan.etiquetas.passos.Driver;
import io.github.vitrasan.etiquetas.passos.Mundo;
import io.restassured.path.json.JsonPath;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import tools.jackson.databind.json.JsonMapper;

/** Só entra no glue da suíte de domínio. */
public class CamadaDominio {

    private final Mundo mundo;

    public CamadaDominio(Mundo mundo) {
        this.mundo = mundo;
    }

    @Before
    public void escolherDriver() {
        mundo.usar(new DriverDominio(mundo.sistema()));
    }

    private record DriverDominio(SistemaEtiquetas sistema) implements Driver {

        private static final JsonMapper JSON = JsonMapper.shared();

        private static Resposta executar(Supplier<Object> operacao) {
            try {
                return new Resposta(true, json(operacao.get()));
            } catch (ErroNegocio e) {
                return new Resposta(false, json(Map.of("codigo", e.codigo(), "mensagem", e.getMessage())));
            }
        }

        private static JsonPath json(Object o) {
            return JsonPath.from(JSON.writeValueAsString(o));
        }

        @Override
        public Resposta cadastrarVeiculo(String vin, String modelo, int anoModelo) {
            return executar(() -> sistema.cadastrarVeiculo(vin, modelo, anoModelo));
        }

        @Override
        public Resposta consultarVeiculo(String vin) {
            return executar(() -> sistema.consultarVeiculo(vin));
        }

        @Override
        public Resposta historico(String vin) {
            return executar(() -> sistema.historico(vin));
        }

        @Override
        public Resposta imprimir(String vin, String usuario) {
            return executar(() -> sistema.imprimir(vin, usuario));
        }

        @Override
        public Resposta reimprimir(String vin, String usuario, String motivo, List<Integer> etiquetas) {
            return executar(() -> sistema.reimprimir(vin, usuario, motivo, etiquetas));
        }

        @Override
        public Resposta liberar(String vin, String usuario, String motivo) {
            return executar(() -> sistema.liberar(vin, usuario, motivo));
        }

        @Override
        public Resposta registrarContagem(BigDecimal quantidade, String usuario) {
            return executar(() -> sistema.registrarContagem(quantidade, usuario));
        }

        @Override
        public Resposta estoque() {
            return executar(sistema::estoque);
        }
    }
}
