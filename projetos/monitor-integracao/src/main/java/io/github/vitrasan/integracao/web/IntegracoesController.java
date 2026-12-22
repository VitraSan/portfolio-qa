package io.github.vitrasan.integracao.web;

import io.github.vitrasan.integracao.Integracao;
import io.github.vitrasan.integracao.Integracoes;
import io.github.vitrasan.integracao.Integracoes.Pagina;
import io.github.vitrasan.integracao.Integracoes.Resumo;
import io.github.vitrasan.integracao.dominio.Recusa;
import io.github.vitrasan.integracao.dominio.StatusIntegracao;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Rotas protegidas pela chave de API. O corpo chega como mapa para a validação ver os tipos como vieram no JSON. */
@RestController
@RequestMapping("/api/integracoes")
class IntegracoesController {

    private static final int LIMITE_MAXIMO = 100;

    private final Integracoes integracoes;

    IntegracoesController(Integracoes integracoes) {
        this.integracoes = integracoes;
    }

    @PostMapping
    ResponseEntity<Integracao> receber(@RequestBody(required = false) Map<String, Object> dados) {
        Integracao nova = integracoes.receber(ouVazio(dados));
        return ResponseEntity.created(URI.create("/api/integracoes/" + nova.id())).body(nova);
    }

    @GetMapping
    Pagina listar(
            @RequestParam Optional<String> status,
            @RequestParam Optional<String> modelo,
            @RequestParam(defaultValue = "1") String pagina,
            @RequestParam(defaultValue = "20") String limite) {
        List<String> erros = new ArrayList<>();
        Optional<StatusIntegracao> filtro = status.flatMap(IntegracoesController::status);
        if (status.isPresent() && filtro.isEmpty()) {
            erros.add("status deve ser um de: " + Arrays.stream(StatusIntegracao.values()).map(Enum::name)
                    .collect(Collectors.joining(", ")));
        }
        int numeroPagina = inteiro(pagina);
        if (numeroPagina < 1) {
            erros.add("pagina deve ser um inteiro maior que zero");
        }
        int tamanho = inteiro(limite);
        if (tamanho < 1 || tamanho > LIMITE_MAXIMO) {
            erros.add("limite deve ser um inteiro entre 1 e " + LIMITE_MAXIMO);
        }
        if (!erros.isEmpty()) {
            throw new Recusa(erros);
        }
        return integracoes.listar(filtro.orElse(null), modelo.filter(m -> !m.isEmpty()).orElse(null), numeroPagina, tamanho);
    }

    @PostMapping("/processar")
    Resumo processar() {
        return integracoes.processarPendentes();
    }

    @GetMapping("/{id}")
    Integracao buscar(@PathVariable long id) {
        return integracoes.buscar(id);
    }

    @PatchMapping("/{id}")
    Integracao corrigir(@PathVariable long id, @RequestBody(required = false) Map<String, Object> alteracoes) {
        return integracoes.corrigir(id, ouVazio(alteracoes));
    }

    @PostMapping("/{id}/reprocessar")
    Integracao reprocessar(@PathVariable long id) {
        return integracoes.reprocessar(id);
    }

    private static Map<String, Object> ouVazio(Map<String, Object> corpo) {
        return corpo == null ? Map.of() : corpo;
    }

    private static Optional<StatusIntegracao> status(String texto) {
        return Arrays.stream(StatusIntegracao.values()).filter(s -> s.name().equalsIgnoreCase(texto)).findFirst();
    }

    /** 0, que nenhum dos parâmetros aceita, quando o texto não é um inteiro. */
    private static int inteiro(String texto) {
        try {
            return Integer.parseInt(texto);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
