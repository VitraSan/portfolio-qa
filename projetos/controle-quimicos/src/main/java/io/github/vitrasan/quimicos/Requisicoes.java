package io.github.vitrasan.quimicos;

import io.github.vitrasan.quimicos.RegraVioladaException.Tipo;
import io.github.vitrasan.quimicos.dominio.Cancelamento;
import io.github.vitrasan.quimicos.dominio.FechamentoAutomatico;
import io.github.vitrasan.quimicos.dominio.FechamentoAutomatico.Fechamento;
import io.github.vitrasan.quimicos.dominio.Local;
import io.github.vitrasan.quimicos.dominio.Lote;
import io.github.vitrasan.quimicos.dominio.NovaRequisicao;
import io.github.vitrasan.quimicos.dominio.Produto;
import io.github.vitrasan.quimicos.dominio.SugestaoFefo;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class Requisicoes {

    public record Aberta(DetalheRequisicao requisicao, SugestaoFefo sugestao) { }

    private final Repositorio repositorio;
    private final Clock relogio;

    Requisicoes(Repositorio repositorio, Clock relogio) {
        this.repositorio = repositorio;
        this.relogio = relogio;
    }

    public Aberta abrir(NovaRequisicao nova) {
        List<String> erros = nova.erros();
        if (!erros.isEmpty()) {
            throw new RegraVioladaException(Tipo.DADOS_INVALIDOS, erros);
        }
        Produto produto = repositorio.produto(nova.idDoProduto())
                .orElseThrow(() -> new RegraVioladaException(Tipo.NAO_ENCONTRADO, "Produto não encontrado"));
        SugestaoFefo sugestao = SugestaoFefo.calcular(repositorio.lotes(produto.id()), nova.quantidadePedida(), hoje());
        if (!sugestao.suficiente()) {
            throw new RegraVioladaException(Tipo.SALDO_INSUFICIENTE,
                    "Saldo disponível insuficiente: faltam %s %s (lotes vencidos não contam)"
                            .formatted(sugestao.faltante().toPlainString(), produto.unidade()));
        }
        long id = repositorio.inserirRequisicao(produto.id(), nova.quantidadePedida(),
                nova.solicitante().strip(), nova.setor().strip(), agora());
        return new Aberta(buscar(id), sugestao);
    }

    public DetalheRequisicao cancelar(long id, String motivo) {
        DetalheRequisicao r = buscar(id);
        Cancelamento.impedimento(r.status(), motivo).ifPresent(m -> {
            throw new RegraVioladaException(Tipo.CONFLITO, m);
        });
        if (!repositorio.cancelar(id, motivo.strip(), agora())) {
            throw new RegraVioladaException(Tipo.CONFLITO, "A requisição foi alterada por outra pessoa. Atualize a tela.");
        }
        return buscar(id);
    }

    @Transactional(readOnly = true)
    public DetalheRequisicao buscar(long id) {
        return repositorio.requisicao(id)
                .orElseThrow(() -> new RegraVioladaException(Tipo.NAO_ENCONTRADO, "Requisição não encontrada"));
    }

    public List<DetalheRequisicao> listar(String status, long antesDe) {
        fecharAtendidas();
        return repositorio.requisicoes(status, antesDe);
    }

    /** Transferência de estoque, como o ERP registraria ao entregar o material. Devolve as requisições fechadas. */
    public List<Long> registrarEntrega(long produtoId, String lote, BigDecimal quantidade, String destino) {
        Lote origem = repositorio.lote(produtoId, lote, Local.ALMOXARIFADO)
                .orElseThrow(() -> new RegraVioladaException(Tipo.NAO_ENCONTRADO, "Lote não encontrado no almoxarifado"));
        if (quantidade.signum() <= 0 || !NovaRequisicao.cabeNoBanco(quantidade)) {
            throw new RegraVioladaException(Tipo.DADOS_INVALIDOS, "Quantidade deve ser maior que zero, com até 3 casas decimais");
        }
        if (!repositorio.baixarSaldo(origem.id(), quantidade)) {
            throw new RegraVioladaException(Tipo.SALDO_INSUFICIENTE, "Saldo do lote insuficiente");
        }
        repositorio.inserirMovimentacao(origem, quantidade, destino, agora());
        return fecharAtendidas();
    }

    public List<Long> fecharAtendidas() {
        List<Fechamento> fechamentos =
                FechamentoAutomatico.calcular(repositorio.pendentesParaFechar(), repositorio.movimentacoesComSobra());
        LocalDateTime quando = agora();
        for (Fechamento f : fechamentos) {
            repositorio.atender(f.requisicaoId(), quando);
            f.consumos().forEach(repositorio::consumir);
        }
        return fechamentos.stream().map(Fechamento::requisicaoId).toList();
    }

    /** "Hoje" no fuso da fábrica, não em UTC: às 22h em São Paulo o lote que vence hoje ainda vale. */
    public LocalDate hoje() {
        return LocalDate.now(relogio);
    }

    private LocalDateTime agora() {
        return LocalDateTime.ofInstant(relogio.instant(), ZoneOffset.UTC).truncatedTo(ChronoUnit.SECONDS);
    }
}
