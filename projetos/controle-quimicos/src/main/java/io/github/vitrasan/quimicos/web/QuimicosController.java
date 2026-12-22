package io.github.vitrasan.quimicos.web;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import io.github.vitrasan.quimicos.DetalheRequisicao;
import io.github.vitrasan.quimicos.Repositorio;
import io.github.vitrasan.quimicos.Requisicoes;
import io.github.vitrasan.quimicos.dominio.Local;
import io.github.vitrasan.quimicos.dominio.Lote;
import io.github.vitrasan.quimicos.dominio.NovaRequisicao;
import io.github.vitrasan.quimicos.dominio.Produto;
import io.github.vitrasan.quimicos.dominio.SituacaoValidade;
import io.github.vitrasan.quimicos.dominio.SugestaoFefo.Retirada;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class QuimicosController {

    record LoteNaTela(String lote, LocalDate validade, BigDecimal saldo, String local, SituacaoValidade statusValidade) { }

    record ProdutoNaTela(@JsonUnwrapped Produto produto, BigDecimal saldoDisponivel, List<LoteNaTela> lotes) { }

    record RequisicaoAberta(@JsonUnwrapped DetalheRequisicao requisicao, List<Retirada> sugestaoFefo) { }

    record PedidoCancelamento(String motivo) { }

    record Entrega(String produtoId, String lote, String quantidade, String localDestino) { }

    record Fechadas(List<Long> fechadas) { }

    private final Requisicoes requisicoes;
    private final Repositorio repositorio;

    QuimicosController(Requisicoes requisicoes, Repositorio repositorio) {
        this.requisicoes = requisicoes;
        this.repositorio = repositorio;
    }

    @GetMapping("/produtos")
    List<ProdutoNaTela> produtos() {
        LocalDate hoje = requisicoes.hoje();
        return repositorio.produtos().stream().map(p -> naTela(p, repositorio.lotes(p.id()), hoje)).toList();
    }

    @GetMapping("/requisicoes")
    List<DetalheRequisicao> listar(@RequestParam(required = false) String status,
                                   @RequestParam(name = "antes_de", required = false) Long antesDe) {
        return requisicoes.listar(status == null || status.isBlank() ? null : status.toUpperCase(Locale.ROOT),
                antesDe == null ? Long.MAX_VALUE : antesDe);
    }

    @GetMapping("/requisicoes/{id}")
    DetalheRequisicao buscar(@PathVariable long id) {
        return requisicoes.buscar(id);
    }

    @PostMapping("/requisicoes")
    @ResponseStatus(HttpStatus.CREATED)
    RequisicaoAberta abrir(@RequestBody NovaRequisicao nova) {
        Requisicoes.Aberta aberta = requisicoes.abrir(nova);
        return new RequisicaoAberta(aberta.requisicao(), aberta.sugestao().retiradas());
    }

    @PostMapping("/requisicoes/{id}/cancelar")
    DetalheRequisicao cancelar(@PathVariable long id, @RequestBody PedidoCancelamento pedido) {
        return requisicoes.cancelar(id, pedido.motivo());
    }

    @PostMapping("/erp/movimentacoes")
    @ResponseStatus(HttpStatus.CREATED)
    Fechadas entregar(@RequestBody Entrega e) {
        long produtoId = NovaRequisicao.numero(e.produtoId()).map(BigDecimal::longValue).orElse(0L);
        BigDecimal quantidade = NovaRequisicao.numero(e.quantidade()).orElse(BigDecimal.ZERO);
        String destino = e.localDestino() == null ? Local.PRODUCAO : e.localDestino();
        return new Fechadas(requisicoes.registrarEntrega(produtoId, e.lote(), quantidade, destino));
    }

    @PostMapping("/auto-fechamento")
    Fechadas fechar() {
        return new Fechadas(requisicoes.fecharAtendidas());
    }

    private static ProdutoNaTela naTela(Produto produto, List<Lote> lotes, LocalDate hoje) {
        BigDecimal disponivel = lotes.stream().filter(l -> l.disponivel(hoje)).map(Lote::saldo)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ProdutoNaTela(produto, disponivel, lotes.stream()
                .map(l -> new LoteNaTela(l.lote(), l.validade(), l.saldo(), l.local(), l.situacao(hoje))).toList());
    }
}
