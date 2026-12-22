package io.github.vitrasan.integracao.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Apontamento de produção já validado e normalizado. */
public record Apontamento(
        String ordem,
        String vin,
        String modelo,
        int quantidade,
        BigDecimal custo,
        String situacaoVeiculo,
        LocalDate dataProducao,
        LocalTime horaProducao) {

    /**
     * @param dados JSON enviado pelo MES
     * @throws Recusa com todos os erros encontrados
     */
    public static Apontamento de(Map<String, Object> dados, LocalDate hoje) {
        List<String> erros = erros(dados, hoje);
        if (!erros.isEmpty()) {
            throw new Recusa(erros);
        }
        return new Apontamento(
                (String) dados.get("ordem"),
                (String) dados.get("vin"),
                ((String) dados.get("modelo")).strip(),
                Campos.inteiroPositivo(dados.get("quantidade")).orElseThrow(),
                Campos.naoNegativo(dados.get("custo")).orElseThrow(),
                ((String) dados.getOrDefault("situacao_veiculo", "")).strip(),
                Campos.data(dados.get("data_producao")).orElseThrow(),
                Campos.hora(dados.get("hora_producao")).orElseThrow());
    }

    static List<String> erros(Map<String, Object> d, LocalDate hoje) {
        List<String> erros = new ArrayList<>();
        if (!Campos.ordemValida(d.get("ordem"))) {
            erros.add("ordem deve seguir o formato OP000000");
        }
        if (!Campos.vinValido(d.get("vin"))) {
            erros.add("vin deve ter 17 caracteres alfanuméricos, sem I, O ou Q");
        }
        if (!(d.get("modelo") instanceof String modelo) || modelo.isBlank()) {
            erros.add("modelo é obrigatório");
        }
        if (Campos.inteiroPositivo(d.get("quantidade")).isEmpty()) {
            erros.add("quantidade deve ser um inteiro maior que zero");
        }
        Optional<BigDecimal> custo = Campos.naoNegativo(d.get("custo"));
        if (custo.isEmpty()) {
            erros.add("custo deve ser um número maior ou igual a zero");
        } else if (!Campos.cabeNoBanco(custo.get())) {
            erros.add(Campos.CUSTO_GRANDE_DEMAIS);
        }
        if (d.containsKey("situacao_veiculo") && !(d.get("situacao_veiculo") instanceof String)) {
            erros.add("situacao_veiculo deve ser texto");
        }
        Optional<LocalDate> data = Campos.data(d.get("data_producao"));
        if (data.isEmpty()) {
            erros.add("data_producao deve ser uma data válida no formato AAAA-MM-DD");
        } else if (data.get().isAfter(hoje)) {
            erros.add("data_producao não pode ser futura");
        }
        if (Campos.hora(d.get("hora_producao")).isEmpty()) {
            erros.add("hora_producao deve estar no formato HH:MM ou HHMM");
        }
        return erros;
    }
}
