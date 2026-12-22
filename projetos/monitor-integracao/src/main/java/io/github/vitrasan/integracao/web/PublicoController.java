package io.github.vitrasan.integracao.web;

import io.github.vitrasan.integracao.Integracoes;
import io.github.vitrasan.integracao.Painel;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Rotas que não pedem chave. */
@RestController
class PublicoController {

    private final Integracoes integracoes;

    PublicoController(Integracoes integracoes) {
        this.integracoes = integracoes;
    }

    @GetMapping("/api/saude")
    Map<String, String> saude() {
        return Map.of("status", "ok");
    }

    @GetMapping("/api/painel")
    Painel painel() {
        return integracoes.painel();
    }
}
