package io.github.vitrasan.integracao;

import io.github.vitrasan.integracao.dominio.Apontamento;
import io.github.vitrasan.integracao.dominio.Correcao;
import io.github.vitrasan.integracao.dominio.Processamento;
import io.github.vitrasan.integracao.dominio.Recusa;
import io.github.vitrasan.integracao.dominio.Recusa.Tipo;
import io.github.vitrasan.integracao.dominio.StatusIntegracao;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class Integracoes {

    public record Pagina(List<Integracao> dados, int pagina, int limite, long total) { }

    public record Resumo(int processados, int integrados, int erros) { }

    private final Fila fila;
    private final Clock relogio;

    Integracoes(Fila fila, Clock relogio) {
        this.fila = fila;
        this.relogio = relogio;
    }

    /** O MES reenvia quando não recebe resposta; ordem + VIN repetidos não podem virar dois lançamentos no ERP. */
    public Integracao receber(Map<String, Object> dados) {
        Apontamento a = Apontamento.de(dados, LocalDate.now(relogio));
        fila.idDe(a.ordem(), a.vin()).ifPresent(id -> {
            throw new Recusa(Tipo.CONFLITO, "Apontamento já recebido para esta ordem e VIN (id %d)".formatted(id));
        });
        return buscar(fila.inserir(a, agora()));
    }

    @Transactional(readOnly = true)
    public Integracao buscar(long id) {
        return fila.buscar(id).orElseThrow(Recusa::naoEncontrada);
    }

    /** @param status nulo = todos; o mesmo vale para o modelo */
    @Transactional(readOnly = true)
    public Pagina listar(StatusIntegracao status, String modelo, int pagina, int limite) {
        String filtroStatus = status == null ? null : status.name();
        List<Integracao> dados = fila.listar(filtroStatus, modelo, limite, (pagina - 1L) * limite);
        return new Pagina(dados, pagina, limite, fila.contar(filtroStatus, modelo));
    }

    public Resumo processarPendentes() {
        List<Integracao> pendentes = fila.pendentesParaProcessar();
        LocalDateTime quando = agora();
        int integrados = 0;
        for (Integracao i : pendentes) {
            Processamento p = Processamento.avaliar(i.custo(), i.situacaoVeiculo());
            fila.gravarProcessamento(i.id(), p, quando);
            integrados += p.status() == StatusIntegracao.INTEGRADO ? 1 : 0;
        }
        return new Resumo(pendentes.size(), integrados, pendentes.size() - integrados);
    }

    public Integracao corrigir(long id, Map<String, Object> alteracoes) {
        Integracao atual = fila.buscarParaAlterar(id).orElseThrow(Recusa::naoEncontrada);
        fila.corrigir(id, Correcao.de(alteracoes, atual.status()));
        return buscar(id);
    }

    public Integracao reprocessar(long id) {
        Integracao atual = fila.buscarParaAlterar(id).orElseThrow(Recusa::naoEncontrada);
        if (atual.status() != StatusIntegracao.ERRO) {
            throw new Recusa(Tipo.CONFLITO,
                    "Só é possível reprocessar registros com erro (status atual: %s)".formatted(atual.status()));
        }
        fila.devolver(id);
        return buscar(id);
    }

    @Transactional(readOnly = true)
    public Painel painel() {
        Map<String, Long> porMotivo = fila.motivosDeErro().stream()
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        List<Painel.ErrosPorMotivo> erros = porMotivo.entrySet().stream()
                .map(e -> new Painel.ErrosPorMotivo(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(Painel.ErrosPorMotivo::quantidade).reversed()
                        .thenComparing(Painel.ErrosPorMotivo::motivo))
                .toList();
        return new Painel(fila.totais(), erros, fila.ultimaIntegrada().orElse(null));
    }

    private LocalDateTime agora() {
        return LocalDateTime.ofInstant(relogio.instant(), ZoneOffset.UTC).truncatedTo(ChronoUnit.SECONDS);
    }
}
