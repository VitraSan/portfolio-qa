package io.github.vitrasan.miniteste;

import java.lang.reflect.Array;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;
import java.util.stream.IntStream;

/** Igualdade exata e profunda: 1 não é igual a "1" nem a 1L, e arrays são comparados pelo conteúdo. */
final class Diferenca {

    private Diferenca() {
    }

    /** Descrição da primeira diferença, com o caminho até ela; vazio se forem iguais. */
    static Optional<String> entre(Object a, Object b) {
        return entre(a, b, "$");
    }

    private static Optional<String> entre(Object a, Object b, String caminho) {
        if (a == null || b == null) {
            return a == b ? Optional.empty() : Optional.of("%s: %s ≠ %s".formatted(caminho, mostrar(a), mostrar(b)));
        }
        if (a.getClass().isArray() && a.getClass() == b.getClass()) {
            return listas(lista(a), lista(b), caminho);
        }
        if (a instanceof List<?> x && b instanceof List<?> y) {
            return listas(x, y, caminho);
        }
        if (a instanceof Map<?, ?> x && b instanceof Map<?, ?> y) {
            return mapas(x, y, caminho);
        }
        if (a.getClass() != b.getClass()) {
            return Optional.of("%s: tipo %s ≠ %s".formatted(caminho, tipo(a), tipo(b)));
        }
        return a.equals(b) ? Optional.empty() : Optional.of("%s: %s ≠ %s".formatted(caminho, mostrar(a), mostrar(b)));
    }

    private static Optional<String> listas(List<?> a, List<?> b, String caminho) {
        if (a.size() != b.size()) {
            return Optional.of("%s: tamanho %d ≠ %d".formatted(caminho, a.size(), b.size()));
        }
        return IntStream.range(0, a.size())
                .mapToObj(i -> entre(a.get(i), b.get(i), "%s[%d]".formatted(caminho, i)))
                .flatMap(Optional::stream).findFirst();
    }

    private static Optional<String> mapas(Map<?, ?> a, Map<?, ?> b, String caminho) {
        if (!a.keySet().equals(b.keySet())) {
            return Optional.of("%s: chaves %s ≠ %s".formatted(caminho, chaves(a), chaves(b)));
        }
        return a.keySet().stream().map(k -> entre(a.get(k), b.get(k), caminho + "." + k)).flatMap(Optional::stream).findFirst();
    }

    private static TreeSet<String> chaves(Map<?, ?> m) {
        TreeSet<String> nomes = new TreeSet<>();
        m.keySet().forEach(k -> nomes.add(Objects.toString(k)));
        return nomes;
    }

    private static List<?> lista(Object array) {
        return IntStream.range(0, Array.getLength(array)).mapToObj(i -> Array.get(array, i)).toList();
    }

    private static String tipo(Object o) {
        return o.getClass().getSimpleName();
    }

    private static String mostrar(Object o) {
        return o instanceof CharSequence ? "\"" + o + "\"" : String.valueOf(o);
    }
}
