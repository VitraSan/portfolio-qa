package io.github.vitrasan.miniteste;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** Harness de testes mínimo, para ambientes sem framework. Roda todos os testes, mesmo que algum falhe. */
public final class Suite {

    /** @param erro vazio quando o teste passou */
    public record Resultado(String nome, Optional<String> erro, Duration duracao) {
        public boolean passou() {
            return erro.isEmpty();
        }
    }

    public record Relatorio(List<Resultado> resultados) {
        public long passaram() {
            return resultados.stream().filter(Resultado::passou).count();
        }

        public long falharam() {
            return resultados.size() - passaram();
        }

        @Override
        public String toString() {
            return resultados.stream()
                    .map(r -> (r.passou() ? "ok     " : "FALHOU ") + r.nome() + r.erro().map(e -> "\n       " + e).orElse(""))
                    .collect(Collectors.joining("\n", "", "\n\n%d passaram, %d falharam".formatted(passaram(), falharam())));
        }
    }

    private final Map<String, Verifica.Acao> testes = new LinkedHashMap<>();

    public Suite teste(String nome, Verifica.Acao acao) {
        if (testes.putIfAbsent(nome, acao) != null) {
            throw new IllegalArgumentException("teste repetido: " + nome);
        }
        return this;
    }

    public Relatorio rodar() {
        return new Relatorio(testes.entrySet().stream().map(t -> rodar(t.getKey(), t.getValue())).toList());
    }

    private static Resultado rodar(String nome, Verifica.Acao acao) {
        long inicio = System.nanoTime();
        Optional<String> erro = Optional.empty();
        try {
            acao.executar();
        } catch (TesteFalhou e) {
            erro = Optional.of(String.valueOf(e.getMessage()));
        } catch (Exception | AssertionError e) {
            erro = Optional.of("erro inesperado (%s): %s".formatted(e.getClass().getSimpleName(), e.getMessage()));
        }
        return new Resultado(nome, erro, Duration.ofNanos(System.nanoTime() - inicio));
    }
}
