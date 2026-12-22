package io.github.vitrasan.integracao.web;

import com.networknt.schema.Error;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import io.restassured.response.Response;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.dataformat.yaml.YAMLMapper;

/**
 * Teste de contrato: confere se a resposta está documentada no openapi.yaml e se o corpo bate com o schema
 * (campos, tipos, formatos e campos extras).
 *
 * <p>Uso: {@code Contrato.conferir(resposta, "post", "/api/integracoes")}
 */
final class Contrato {

    private static final JsonNode SPEC = ler();
    private static final SchemaRegistry REGISTRO = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12);
    private static final Map<String, Schema> SCHEMAS = new ConcurrentHashMap<>();

    private Contrato() {
    }

    static Response conferir(Response resposta, String metodo, String rota) {
        conferir(resposta.statusCode(), resposta.asString(), metodo, rota);
        return resposta;
    }

    static void conferir(int status, String corpo, String metodo, String rota) {
        String operacao = "%d de %s %s".formatted(status, metodo.toUpperCase(), rota);
        Schema schema = SCHEMAS.computeIfAbsent(operacao, o -> schema(status, metodo, rota, operacao));
        List<Error> erros = schema.validate(JsonMapper.shared().readTree(corpo));
        if (!erros.isEmpty()) {
            throw new AssertionError("Resposta %s fora do contrato:%n%s%n%nCorpo: %s".formatted(
                    operacao, erros.stream().map(Error::toString).collect(Collectors.joining("\n")), corpo));
        }
    }

    private static Schema schema(int status, String metodo, String rota, String operacao) {
        JsonNode resposta = SPEC.path("paths").path(rota).path(metodo).path("responses").path(String.valueOf(status));
        if (resposta.has("$ref")) {
            resposta = SPEC.at(resposta.get("$ref").asString().substring(1));
        }
        JsonNode schema = resposta.path("content").path("application/json").path("schema");
        if (!schema.isObject()) {
            throw new AssertionError("Resposta %s não está documentada no openapi.yaml".formatted(operacao));
        }
        // Os $ref internos (#/components/...) são resolvidos contra a raiz deste schema
        ObjectNode raiz = ((ObjectNode) schema).deepCopy();
        raiz.set("components", SPEC.get("components"));
        return REGISTRO.getSchema(raiz);
    }

    private static JsonNode ler() {
        try (InputStream yaml = Contrato.class.getResourceAsStream("/static/openapi.yaml")) {
            return new YAMLMapper().readTree(yaml);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
