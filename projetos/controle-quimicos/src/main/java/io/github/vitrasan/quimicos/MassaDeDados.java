package io.github.vitrasan.quimicos;

import java.time.Clock;
import java.time.LocalDate;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Dados fictícios. As validades são relativas a "hoje" para a demo nunca envelhecer. */
@Component
public class MassaDeDados implements ApplicationRunner {

    private final JdbcClient jdbc;
    private final Clock relogio;

    MassaDeDados(JdbcClient jdbc, Clock relogio) {
        this.jdbc = jdbc;
        this.relogio = relogio;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        recarregar();
    }

    /** Volta o banco ao estado inicial. Os testes chamam antes de cada caso. */
    @Transactional
    public void recarregar() {
        for (String tabela : new String[] {"movimentacoes", "requisicoes", "lotes", "produtos"}) {
            jdbc.sql("DELETE FROM " + tabela).update();
        }
        produto(1, "QM-0001", "Desengraxante alcalino", "L");
        produto(2, "QM-0002", "Selante de poliuretano", "UN");
        produto(3, "QM-0003", "Primer para vidro", "UN");
        produto(4, "QM-0004", "Fluido de freio DOT 4", "L");
        produto(5, "QM-0005", "Graxa de lítio", "KG");

        lote(1, "L-DES-01", -5, 20); // vencido: nunca deve ser sugerido
        lote(1, "L-DES-02", 10, 15); // vence primeiro: FEFO deve pegar este antes
        lote(1, "L-DES-03", 120, 60);
        lote(2, "L-SEL-01", 25, 40);
        lote(2, "L-SEL-02", 200, 80);
        lote(3, "L-PRI-01", 90, 12);
        lote(4, "L-FRE-01", 300, 100);
        lote(5, "L-GRA-01", -1, 8); // único lote vencido: produto sem saldo utilizável
    }

    private void produto(long id, String codigo, String descricao, String unidade) {
        jdbc.sql("INSERT INTO produtos VALUES (?, ?, ?, ?)").params(id, codigo, descricao, unidade).update();
    }

    private void lote(long produtoId, String lote, int diasAteVencer, int saldo) {
        jdbc.sql("INSERT INTO lotes (produto_id, lote, validade, saldo, local) VALUES (?, ?, ?, ?, 'QUI')")
                .params(produtoId, lote, LocalDate.now(relogio).plusDays(diasAteVencer), saldo).update();
    }
}
