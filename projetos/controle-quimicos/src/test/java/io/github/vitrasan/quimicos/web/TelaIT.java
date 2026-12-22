package io.github.vitrasan.quimicos.web;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Tracing;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.RequestOptions;
import io.github.vitrasan.quimicos.MassaDeDados;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@DisplayName("Jornadas na tela")
class TelaIT {

    private static Playwright playwright;
    private static Browser navegador;

    @LocalServerPort
    private int porta;
    @Autowired
    private MassaDeDados massa;
    @Autowired
    private JdbcClient jdbc;

    private BrowserContext contexto;
    private Page pagina;

    @BeforeAll
    static void abrirNavegador() {
        playwright = Playwright.create();
        navegador = playwright.chromium().launch();
    }

    @AfterAll
    static void fecharNavegador() {
        playwright.close();
    }

    @BeforeEach
    void abrirTela() {
        massa.recarregar();
        contexto = navegador.newContext(new Browser.NewContextOptions().setBaseURL("http://localhost:" + porta));
        contexto.tracing().start(new Tracing.StartOptions().setScreenshots(true).setSnapshots(true));
        pagina = contexto.newPage();
        pagina.navigate("/");
        assertThat(campo("campo-produto").locator("option")).hasCount(6); // "Selecione" + 5 produtos
    }

    /** O trace de cada jornada fica em target/traces e abre no Trace Viewer do Playwright. */
    @AfterEach
    void guardarTrace(TestInfo teste) {
        String nome = teste.getTestMethod().orElseThrow().getName();
        contexto.tracing().stop(new Tracing.StopOptions().setPath(Path.of("target", "traces", nome + ".zip")));
        contexto.close();
    }

    private Locator campo(String testId) {
        return pagina.getByTestId(testId);
    }

    private Locator linhaDe(String solicitante) {
        return campo("tabela-requisicoes").locator("tr", new Locator.LocatorOptions().setHasText(solicitante));
    }

    private Locator botaoCancelar(String solicitante) {
        return linhaDe(solicitante).getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Cancelar"));
    }

    private void solicitar(int produtoId, String quantidade, String solicitante) {
        campo("campo-produto").selectOption(String.valueOf(produtoId));
        campo("campo-quantidade").fill(quantidade);
        campo("campo-solicitante").fill(solicitante);
        campo("campo-setor").selectOption("Pintura");
        campo("btn-solicitar").click();
    }

    @Test
    @DisplayName("abre requisição e sugere os lotes pela regra FEFO")
    void abreRequisicao() {
        solicitar(1, "20", "Ana");
        assertThat(campo("mensagem")).containsText("aberta com sucesso");
        assertThat(campo("sugestao-fefo")).containsText("L-DES-02 → 15");
        assertThat(campo("sugestao-fefo")).containsText("L-DES-03 → 5");
        assertThat(campo("sugestao-fefo")).not().containsText("L-DES-01"); // lote vencido
        assertThat(linhaDe("Ana").getByTestId("status")).hasText("PENDENTE");
    }

    @Test
    @DisplayName("mostra os erros de validação ao enviar o formulário vazio")
    void formularioVazio() {
        campo("btn-solicitar").click();
        assertThat(campo("mensagem")).containsText("Produto é obrigatório");
        assertThat(campo("mensagem")).containsText("Quantidade deve ser maior que zero");
        assertThat(campo("mensagem")).containsText("Setor é obrigatório");
    }

    @Test
    @DisplayName("bloqueia requisição de produto que só tem lote vencido")
    void loteVencido() {
        solicitar(5, "1", "Bruno");
        assertThat(campo("mensagem")).containsText("Saldo disponível insuficiente");
        assertThat(linhaDe("Bruno")).hasCount(0);
    }

    @Test
    @DisplayName("destaca lotes vencidos e próximos do vencimento no estoque")
    void destaqueDeValidade() {
        Locator estoque = campo("tabela-estoque");
        assertThat(estoque.locator("tr[data-lote='L-DES-01']")).containsText("Vencido");
        assertThat(estoque.locator("tr[data-lote='L-DES-02']")).containsText("Vence em breve");
        assertThat(estoque.locator("tr[data-lote='L-DES-03']")).containsText("OK");
    }

    @Test
    @DisplayName("cancela requisição exigindo o motivo")
    void cancela() {
        solicitar(2, "2", "Carla");
        botaoCancelar("Carla").click();
        campo("btn-confirmar-cancelamento").click();
        assertThat(campo("erro-cancelar")).containsText("Informe o motivo");

        campo("campo-motivo").fill("Pedido em duplicidade");
        campo("btn-confirmar-cancelamento").click();
        assertThat(campo("dialogo-cancelar")).not().isVisible();
        assertThat(linhaDe("Carla").getByTestId("status")).hasText("CANCELADA");
        assertThat(botaoCancelar("Carla")).hasCount(0);
    }

    @Test
    @DisplayName("fecha automaticamente quando o ERP registra a entrega na produção")
    void fechamentoAutomatico() {
        solicitar(4, "3", "Diego");
        assertThat(linhaDe("Diego").getByTestId("status")).hasText("PENDENTE");

        // Simula o almoxarife baixando o material no ERP com destino à produção
        APIResponse entrega = pagina.request().post("/api/erp/movimentacoes", RequestOptions.create()
                .setData(Map.of("produto_id", 4, "lote", "L-FRE-01", "quantidade", 3, "local_destino", "PRD")));
        assertThat(entrega.status()).isEqualTo(201);

        pagina.reload();
        assertThat(linhaDe("Diego").getByTestId("status")).hasText("ATENDIDA");
    }

    @Test
    @DisplayName("filtra a lista de requisições por status")
    void filtra() {
        solicitar(3, "1", "Elisa");
        assertThat(linhaDe("Elisa")).hasCount(1);
        campo("filtro-status").selectOption("CANCELADA");
        assertThat(linhaDe("Elisa")).hasCount(0);
        campo("filtro-status").selectOption("PENDENTE");
        assertThat(linhaDe("Elisa")).hasCount(1);
    }

    @Test
    @DisplayName("texto com HTML aparece como texto, sem executar nada")
    void escapeDeHtml() {
        solicitar(3, "1", "<img src=x onerror=document.title='invadido'>");
        assertThat(linhaDe("<img src=x")).hasCount(1);
        assertThat(pagina.locator("table img")).hasCount(0);
        assertThat(pagina).hasTitle("Controle de Químicos");
    }

    @Test
    @DisplayName("[BUG-004] a tela mostra 100 requisições e traz as mais antigas quando pedido")
    void maisAntigas() {
        assertThat(campo("btn-mais-antigas")).isHidden();
        jdbc.sql("""
                INSERT INTO requisicoes (produto_id, quantidade, solicitante, setor, criada_em)
                SELECT 1, 1, 'Histórico', 'Pintura', TIMESTAMP '2026-01-01 00:00:00' FROM SYSTEM_RANGE(1, 130)""").update();
        pagina.reload();
        assertThat(linhaDe("Histórico")).hasCount(100);
        campo("btn-mais-antigas").click();
        assertThat(linhaDe("Histórico")).hasCount(130);
        assertThat(campo("btn-mais-antigas")).isHidden();
    }
}
