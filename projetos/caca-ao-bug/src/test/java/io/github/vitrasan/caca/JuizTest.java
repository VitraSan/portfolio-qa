package io.github.vitrasan.caca;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.vitrasan.caca.Juiz.Caso;
import io.github.vitrasan.caca.regra.Apontamento;
import io.github.vitrasan.caca.regra.Defeito;
import io.github.vitrasan.caca.regra.Regra;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

class JuizTest {

    private static List<Caso> gabarito() throws IOException {
        return Juiz.ler(Files.readAllLines(Path.of("src/test/resources/casos-de-referencia.csv")));
    }

    @Test
    @DisplayName("10 casos de referência passam na versão correta e pegam os 12 defeitos")
    void referencia() throws IOException {
        assertThat(gabarito()).hasSize(10).allMatch(c -> c.passa(new Regra()::calcular));
        assertThat(Juiz.julgar(gabarito())).hasSize(12).allSatisfy((d, casos) -> assertThat(casos).as(d.descricao()).isNotEmpty());
    }

    @Test
    @DisplayName("tirar qualquer caso de referência deixa um defeito escapar: não há caso sobrando")
    void semSobra() throws IOException {
        for (Caso fora : gabarito()) {
            List<Caso> resto = gabarito().stream().filter(c -> !c.nome().equals(fora.nome())).toList();
            assertThat(Juiz.julgar(resto).values()).as("sem \"%s\"", fora.nome()).anyMatch(List::isEmpty);
        }
    }

    @Test
    @DisplayName("os valores que já vêm na tela não revelam nenhum defeito")
    void entradaInicial() {
        Apontamento a = new Apontamento(LocalDate.of(2026, 3, 10), LocalTime.of(8, 0), LocalTime.of(12, 0), 100, 0, 30);
        assertThat(Defeito.values()).allMatch(d -> d.calcular(a).equals(new Regra().calcular(a)));
    }

    /** {@code mvn -pl projetos/caca-ao-bug test -Dtest=JuizTest -Dcasos=C:/meus-casos.csv} */
    @Test
    @EnabledIfSystemProperty(named = "casos", matches = ".+")
    @DisplayName("os seus casos")
    void seusCasos() throws IOException {
        List<Caso> casos = Juiz.ler(Files.readAllLines(Path.of(System.getProperty("casos"))));
        assertThat(casos.stream().filter(c -> !c.passa(new Regra()::calcular)).map(Caso::nome))
                .as("casos que esperam algo diferente da especificação").isEmpty();
        Map<Defeito, List<String>> placar = Juiz.julgar(casos);
        List<Integer> escaparam = placar.entrySet().stream().filter(e -> e.getValue().isEmpty()).map(e -> e.getKey().numero()).toList();
        assertThat(escaparam).as("pegou %d de %d; versões que escaparam", placar.size() - escaparam.size(), placar.size()).isEmpty();
    }
}
