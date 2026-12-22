package io.github.vitrasan.etiquetas.web;

import io.github.vitrasan.etiquetas.dominio.Estoque;
import io.github.vitrasan.etiquetas.dominio.Evento;
import io.github.vitrasan.etiquetas.dominio.SistemaEtiquetas;
import io.github.vitrasan.etiquetas.dominio.SistemaEtiquetas.Impressao;
import io.github.vitrasan.etiquetas.dominio.SistemaEtiquetas.Liberacao;
import io.github.vitrasan.etiquetas.dominio.SistemaEtiquetas.Reimpressao;
import io.github.vitrasan.etiquetas.dominio.Veiculo;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** O usuário vem no cabeçalho x-usuario (login), como faria um proxy de SSO. */
@RestController
@RequestMapping("/api")
class EtiquetasController {

    private static final String USUARIO = "x-usuario";

    record NovoVeiculo(String vin, String modelo, Integer anoModelo) { }

    record PedidoImpressao(String vin) { }

    record PedidoReimpressao(String vin, String motivo, List<Integer> etiquetas) { }

    record PedidoLiberacao(String vin, String motivo) { }

    record NovaContagem(BigDecimal quantidade) { }

    private final SistemaEtiquetas sistema;

    EtiquetasController(SistemaEtiquetas sistema) {
        this.sistema = sistema;
    }

    @PostMapping("/veiculos")
    @ResponseStatus(HttpStatus.CREATED)
    Veiculo cadastrar(@RequestBody NovoVeiculo v) {
        return sistema.cadastrarVeiculo(v.vin(), v.modelo(), v.anoModelo());
    }

    @GetMapping("/veiculos/{vin}")
    Veiculo consultar(@PathVariable String vin) {
        return sistema.consultarVeiculo(vin);
    }

    @GetMapping("/veiculos/{vin}/historico")
    List<Evento> historico(@PathVariable String vin) {
        return sistema.historico(vin);
    }

    @PostMapping("/impressoes")
    @ResponseStatus(HttpStatus.CREATED)
    Impressao imprimir(@RequestBody PedidoImpressao p, @RequestHeader(name = USUARIO, required = false) String usuario) {
        return sistema.imprimir(p.vin(), usuario);
    }

    @PostMapping("/reimpressoes")
    @ResponseStatus(HttpStatus.CREATED)
    Reimpressao reimprimir(@RequestBody PedidoReimpressao p, @RequestHeader(name = USUARIO, required = false) String usuario) {
        return sistema.reimprimir(p.vin(), usuario, p.motivo(), p.etiquetas());
    }

    @PostMapping("/liberacoes")
    @ResponseStatus(HttpStatus.CREATED)
    Liberacao liberar(@RequestBody PedidoLiberacao p, @RequestHeader(name = USUARIO, required = false) String usuario) {
        return sistema.liberar(p.vin(), usuario, p.motivo());
    }

    @GetMapping("/estoque")
    Estoque estoque() {
        return sistema.estoque();
    }

    @PostMapping("/estoque/reset")
    Estoque contar(@RequestBody NovaContagem c, @RequestHeader(name = USUARIO, required = false) String usuario) {
        return sistema.registrarContagem(c.quantidade(), usuario);
    }
}
