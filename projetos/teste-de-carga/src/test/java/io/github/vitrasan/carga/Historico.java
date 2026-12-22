package io.github.vitrasan.carga;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.concurrent.ForkJoinPool;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

/**
 * Requisições antigas, criadas pela própria API antes da medição. Um sistema em uso tem milhares, e com o banco vazio
 * todo teste de carga passa. Uma em cada 50 fica pendente; o resto é cancelado.
 */
final class Historico {

    private static final Pattern ID = Pattern.compile("\"id\":(\\d+)");
    private final HttpClient http = HttpClient.newHttpClient();
    private final String alvo;

    Historico(String alvo) {
        this.alvo = alvo;
    }

    void criar(int quantidade) {
        try (ForkJoinPool pool = new ForkJoinPool(8)) {
            pool.submit(() -> IntStream.range(0, quantidade).parallel().forEach(this::requisicao)).join();
        }
    }

    private void requisicao(int i) {
        Matcher id = ID.matcher(post("/api/requisicoes", 201, """
                {"produto_id":4,"quantidade":1,"solicitante":"Histórico","setor":"Linha 2"}"""));
        if (i % 50 != 0 && id.find()) {
            post("/api/requisicoes/" + id.group(1) + "/cancelar", 200, "{\"motivo\":\"pedido repetido\"}");
        }
    }

    private String post(String caminho, int esperado, String corpo) {
        try {
            HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(alvo + caminho))
                    .header("content-type", "application/json").POST(BodyPublishers.ofString(corpo)).build(), BodyHandlers.ofString());
            if (r.statusCode() != esperado) {
                throw new IllegalStateException(caminho + " respondeu " + r.statusCode() + ": " + r.body());
            }
            return r.body();
        } catch (IOException e) {
            throw new IllegalStateException("o sistema está no ar em " + alvo + "?", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
