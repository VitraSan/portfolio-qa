package io.github.vitrasan.caca;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.AriaRole;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class JogoIT {

    private static Playwright playwright;
    private static Browser navegador;
    @LocalServerPort
    private int porta;
    private BrowserContext contexto;
    private Page pagina;

    @BeforeAll
    static void abrir() {
        playwright = Playwright.create();
        navegador = playwright.chromium().launch();
    }

    @AfterAll
    static void fechar() {
        playwright.close();
    }

    @BeforeEach
    void abrirJogo() {
        contexto = navegador.newContext(new Browser.NewContextOptions().setPermissions(List.of("clipboard-read", "clipboard-write")));
        pagina = contexto.newPage();
        pagina.navigate("http://localhost:" + porta);
        assertThat(pagina.locator("#versoes button")).hasCount(12);
    }

    @AfterEach
    void fecharJogo() {
        contexto.close();
    }

    private void botao(String nome) {
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(nome).setExact(true)).click();
    }

    @Test
    @DisplayName("achar o defeito marca a versão, compara com o esperado, gera o relato e sobrevive a recarregar")
    void achar() {
        botao("Versão 2");
        botao("Testar");
        assertThat(pagina.locator("#saida")).containsText("de acordo com a especificação");
        assertThat(pagina.locator("#placar")).hasText("0 de 12 defeitos");

        pagina.locator("[name=inicio]").fill("14:00");
        pagina.locator("[name=fim]").fill("16:00");
        botao("Testar");
        assertThat(pagina.locator(".achou")).hasText("Achou! Quem começa às 14:00 em ponto cai no 1º turno");
        assertThat(pagina.locator(".diferente")).hasText(new String[] {"Turno1º2º"});
        assertThat(pagina.locator("#saida")).containsText("2 tentativas");
        botao("Copiar relato do defeito");
        assertThat(pagina.getByText("Copiado")).isVisible();
        org.assertj.core.api.Assertions.assertThat(((String) pagina.evaluate("navigator.clipboard.readText()")).replace("\r", ""))
                .contains("início 14:00, fim 16:00", "## Resultado esperado\nTurno: 2º", "## Resultado obtido\nTurno: 1º");

        pagina.reload();
        assertThat(pagina.locator("#placar")).hasText("1 de 12 defeitos");
        botao("Versão 2, defeito encontrado");
        assertThat(pagina.locator("#tentativas tr")).hasCount(2);
    }

    @Test
    @DisplayName("recusa indevida aparece como diferença, e a dica muda com a versão")
    void recusaEDica() {
        botao("Versão 4");
        botao("Dica");
        assertThat(pagina.locator("#dica")).containsText("inclui");
        pagina.locator("[name=fim]").fill("16:00");
        botao("Testar");
        assertThat(pagina.locator(".diferente")).containsText("Recusado: O apontamento não pode passar de 8 horas");
        botao("Versão 5");
        assertThat(pagina.locator("#dica")).isEmpty();
        assertThat(pagina.locator(".achou")).hasCount(0);
    }
}
