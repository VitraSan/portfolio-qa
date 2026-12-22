package io.github.vitrasan.etiquetas.passos;

import static io.github.vitrasan.etiquetas.passos.Mundo.preparar;
import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.datatable.DataTable;
import io.cucumber.java.ParameterType;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Entao;
import io.cucumber.java.pt.Quando;
import io.github.vitrasan.etiquetas.dominio.Perfil;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class Passos {

    private static final String MOTIVO_PADRAO = "Preparação do cenário de teste";
    private static final Map<String, String> CAMPOS_DO_ESTOQUE = Map.of(
            "saldo inicial", "saldoInicial",
            "consumido", "consumido",
            "saldo", "saldo",
            "veículos restantes", "veiculosRestantes",
            "consumo ALFA", "consumoPorFabricante.ALFA",
            "consumo BETA", "consumoPorFabricante.BETA");

    private final Mundo mundo;

    public Passos(Mundo mundo) {
        this.mundo = mundo;
    }

    /** O {bigdecimal} do Cucumber segue o idioma do arquivo e leria "10.5" como 105 em português. */
    @ParameterType("-?\\d+(?:\\.\\d+)?")
    public BigDecimal quantidade(String texto) {
        return new BigDecimal(texto);
    }

    @ParameterType("\"([\\d, ]*)\"")
    public List<Integer> etiquetas(String texto) {
        return texto.isBlank() ? List.of() : Arrays.stream(texto.split(",")).map(n -> Integer.valueOf(n.strip())).toList();
    }

    // ------------------------------------------------------------ Dado (preparação)

    @Dado("os usuários cadastrados:")
    public void usuarios(DataTable tabela) {
        tabela.asMaps().forEach(u -> mundo.sistema().cadastrarUsuario(u.get("login"), Perfil.valueOf(u.get("perfil"))));
    }

    @Dado("que hoje é {string}")
    public void hoje(String data) {
        mundo.relogio.definir(LocalDate.parse(data));
    }

    @Dado("que o estoque foi contado com {int} etiquetas")
    public void estoqueContado(int quantidade) {
        preparar(mundo.driver().registrarContagem(BigDecimal.valueOf(quantidade), "estoque"), "contagem de " + quantidade);
    }

    @Dado("que o MES enviou os veículos:")
    public void veiculos(DataTable tabela) {
        tabela.asMaps().forEach(v -> veiculo(v.get("vin"), v.get("modelo"), Integer.parseInt(v.get("ano"))));
    }

    @Dado("que o MES enviou o veículo {string} modelo {string} ano {int}")
    public void veiculo(String vin, String modelo, int ano) {
        preparar(mundo.driver().cadastrarVeiculo(vin, modelo, ano), "veículo " + vin);
    }

    @Dado("que o VIN {string} já teve as etiquetas impressas")
    public void jaImpresso(String vin) {
        preparar(mundo.driver().imprimir(vin, "operador"), "impressão de " + vin);
    }

    @Dado("que os VINs já tiveram as etiquetas impressas:")
    public void jaImpressos(DataTable tabela) {
        tabela.asMaps().forEach(v -> jaImpresso(v.get("vin")));
    }

    @Dado("que o VIN {string} já foi reimpresso {int} vezes")
    public void jaReimpresso(String vin, int vezes) {
        for (int i = 1; i <= vezes; i++) {
            preparar(mundo.driver().reimprimir(vin, "admin", MOTIVO_PADRAO, null), "reimpressão " + i);
        }
    }

    @Dado("que o usuário {string} reimprimiu as etiquetas {etiquetas} do VIN {string}")
    public void reimprimiu(String usuario, List<Integer> etiquetas, String vin) {
        preparar(mundo.driver().reimprimir(vin, usuario, MOTIVO_PADRAO, etiquetas), "reimpressão de " + vin);
    }

    @Dado("que o VIN {string} foi liberado")
    public void foiLiberado(String vin) {
        preparar(mundo.driver().liberar(vin, "estoque", MOTIVO_PADRAO), "liberação de " + vin);
    }

    // ------------------------------------------------------------ Quando (ação)

    @Quando("o MES enviar o veículo {string} modelo {string} ano {int}")
    public void enviarVeiculo(String vin, String modelo, int ano) {
        mundo.resposta = mundo.driver().cadastrarVeiculo(vin, modelo, ano);
    }

    @Quando("o usuário {string} imprimir as etiquetas do VIN {string}")
    public void imprimir(String usuario, String vin) {
        mundo.resposta = mundo.driver().imprimir(vin, usuario);
    }

    @Quando("o usuário {string} imprimir as etiquetas do VIN {string} com {int} espaços à direita")
    public void imprimirComEspacos(String usuario, String vin, int espacos) {
        imprimir(usuario, vin + " ".repeat(espacos));
    }

    @Quando("um usuário não identificado imprimir as etiquetas do VIN {string}")
    public void imprimirSemUsuario(String vin) {
        imprimir(null, vin);
    }

    @Quando("o usuário {string} reimprimir o VIN {string} com o motivo {string}")
    public void reimprimir(String usuario, String vin, String motivo) {
        mundo.resposta = mundo.driver().reimprimir(vin, usuario, motivo, null);
    }

    @Quando("o usuário {string} reimprimir as etiquetas {etiquetas} do VIN {string} com o motivo {string}")
    public void reimprimirAlgumas(String usuario, List<Integer> etiquetas, String vin, String motivo) {
        mundo.resposta = mundo.driver().reimprimir(vin, usuario, motivo, etiquetas);
    }

    @Quando("o usuário {string} liberar o VIN {string} com o motivo {string}")
    public void liberar(String usuario, String vin, String motivo) {
        mundo.resposta = mundo.driver().liberar(vin, usuario, motivo);
    }

    @Quando("o usuário {string} registrar uma contagem de {quantidade} etiquetas")
    public void contar(String usuario, BigDecimal quantidade) {
        mundo.resposta = mundo.driver().registrarContagem(quantidade, usuario);
    }

    @Quando("eu consultar o estoque")
    public void consultarEstoque() {
        mundo.resposta = mundo.driver().estoque();
    }

    // ------------------------------------------------------------ Então (verificação)

    @Entao("a operação é aceita")
    public void aceita() {
        assertThat(mundo.resposta.aceita()).as(mundo.resposta.corpo().prettify()).isTrue();
    }

    @Entao("a operação é recusada com o código {string}")
    public void recusada(String codigo) {
        assertThat(mundo.resposta.aceita()).as("esperava recusa %s, mas a operação foi aceita", codigo).isFalse();
        assertThat(mundo.resposta.corpo().getString("codigo")).isEqualTo(codigo);
    }

    @Entao("a mensagem contém {string}")
    public void mensagem(String trecho) {
        assertThat(mundo.resposta.corpo().getString("mensagem")).contains(trecho);
    }

    @Entao("são geradas as etiquetas:")
    public void etiquetasGeradas(DataTable esperadas) {
        List<Map<String, Object>> obtidas = mundo.resposta.corpo().getList("etiquetas");
        assertThat(obtidas).map(e -> colunas(e, "numero", "tipo", "impressora")).isEqualTo(linhas(esperadas));
    }

    @Entao("são reimpressas {int} etiquetas")
    public void quantidadeReimpressa(int quantidade) {
        assertThat(mundo.resposta.corpo().getList("etiquetas")).hasSize(quantidade);
    }

    @Entao("as etiquetas saem nas impressoras {string} e {string} com margem de {int} px")
    public void impressoras(String primeira, String segunda, int margem) {
        assertThat(mundo.resposta.corpo().<String>getList("etiquetas.impressora"))
                .containsExactly(primeira, primeira, segunda, segunda);
        assertThat(mundo.resposta.corpo().<Integer>getList("etiquetas.margem")).hasSize(4).containsOnly(margem);
    }

    @Entao("o VIN {string} fica com status {string}")
    public void status(String vin, String status) {
        assertThat(mundo.driver().consultarVeiculo(vin).corpo().getString("status")).isEqualTo(status);
    }

    @Entao("o VIN {string} é do fabricante {string}")
    public void fabricante(String vin, String fabricante) {
        assertThat(mundo.driver().consultarVeiculo(vin).corpo().getString("fabricante")).isEqualTo(fabricante);
    }

    @Entao("o saldo do estoque é de {int} etiquetas")
    public void saldo(int saldo) {
        assertThat(mundo.driver().estoque().corpo().getInt("saldo")).isEqualTo(saldo);
    }

    @Entao("o histórico do VIN {string} registra:")
    public void historico(String vin, DataTable esperado) {
        List<Map<String, Object>> eventos = mundo.driver().historico(vin).corpo().getList("$");
        assertThat(eventos).map(e -> colunas(e, "tipo", "usuario", "quantidade", "motivo")).isEqualTo(linhas(esperado));
    }

    @Entao("o estoque mostra:")
    public void estoqueMostra(DataTable tabela) {
        tabela.asMap().forEach((campo, valor) -> {
            assertThat(CAMPOS_DO_ESTOQUE).as("campo de estoque desconhecido no cenário").containsKey(campo);
            assertThat(mundo.driver().estoque().corpo().getInt(CAMPOS_DO_ESTOQUE.get(campo))).as(campo)
                    .isEqualTo(Integer.parseInt(valor));
        });
    }

    @Entao("o alerta de estoque baixo está {word}")
    public void alerta(String estado) {
        assertThat(estado).isIn("ativo", "inativo");
        assertThat(mundo.driver().estoque().corpo().getBoolean("alerta")).isEqualTo(estado.equals("ativo"));
    }

    @Entao("a última contagem foi feita por {string} em {string}")
    public void ultimaContagem(String usuario, String data) {
        var estoque = mundo.driver().estoque().corpo();
        assertThat(estoque.getString("ultimoReset.usuario")).isEqualTo(usuario);
        assertThat(estoque.getString("ultimoReset.data")).startsWith(data);
    }

    private static List<List<String>> linhas(DataTable tabela) {
        return tabela.cells().stream().skip(1).map(l -> l.stream().map(c -> Objects.toString(c, "")).toList()).toList();
    }

    private static List<String> colunas(Map<String, Object> objeto, String... nomes) {
        return Arrays.stream(nomes).map(n -> Objects.toString(objeto.get(n), "")).toList();
    }
}
