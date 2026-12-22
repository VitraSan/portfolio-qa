package io.github.vitrasan.etiquetas.passos;

import io.restassured.path.json.JsonPath;
import java.math.BigDecimal;
import java.util.List;

/**
 * Os passos falam só com um driver, e todos os drivers respondem no mesmo formato. Assim um cenário não
 * sabe (nem precisa saber) se está testando o domínio ou a API.
 */
public interface Driver {

    record Resposta(boolean aceita, JsonPath corpo) { }

    Resposta cadastrarVeiculo(String vin, String modelo, int anoModelo);

    Resposta consultarVeiculo(String vin);

    Resposta historico(String vin);

    Resposta imprimir(String vin, String usuario);

    /** @param etiquetas nulo = todas */
    Resposta reimprimir(String vin, String usuario, String motivo, List<Integer> etiquetas);

    Resposta liberar(String vin, String usuario, String motivo);

    Resposta registrarContagem(BigDecimal quantidade, String usuario);

    Resposta estoque();
}
