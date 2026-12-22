package io.github.vitrasan.integracao;

import io.github.vitrasan.integracao.dominio.Apontamento;
import io.github.vitrasan.integracao.dominio.Correcao;
import io.github.vitrasan.integracao.dominio.Processamento;
import io.github.vitrasan.integracao.dominio.StatusIntegracao;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/** Todo o SQL do sistema. Valores sempre por parâmetro. */
@Repository
class Fila {

    private static final String SEPARADOR_DE_MOTIVOS = "; ";
    private static final String FILTRO = " WHERE (:status IS NULL OR status = :status) AND (:modelo IS NULL OR modelo = :modelo)";

    private final JdbcClient jdbc;

    Fila(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    long inserir(Apontamento a, LocalDateTime quando) {
        GeneratedKeyHolder chave = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO integracoes
                  (ordem, vin, modelo, quantidade, custo, situacao_veiculo, data_producao, hora_producao, recebido_em)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""")
                .params(a.ordem(), a.vin(), a.modelo(), a.quantidade(), a.custo(), a.situacaoVeiculo(),
                        a.dataProducao(), a.horaProducao(), quando)
                .update(chave, "id");
        return chave.getKeyAs(Long.class);
    }

    Optional<Long> idDe(String ordem, String vin) {
        return jdbc.sql("SELECT id FROM integracoes WHERE ordem = ? AND vin = ?").params(ordem, vin).query(Long.class).optional();
    }

    Optional<Integracao> buscar(long id) {
        return jdbc.sql("SELECT * FROM integracoes WHERE id = ?").param(id).query(Fila::integracao).optional();
    }

    /** Trava o registro até o fim da transação, para o status conferido ainda valer na hora de gravar. */
    Optional<Integracao> buscarParaAlterar(long id) {
        return jdbc.sql("SELECT * FROM integracoes WHERE id = ? FOR UPDATE").param(id).query(Fila::integracao).optional();
    }

    List<Integracao> pendentesParaProcessar() {
        return jdbc.sql("SELECT * FROM integracoes WHERE status = 'PENDENTE' ORDER BY id FOR UPDATE").query(Fila::integracao).list();
    }

    List<Integracao> listar(String status, String modelo, int limite, long pular) {
        return jdbc.sql("SELECT * FROM integracoes" + FILTRO + " ORDER BY id DESC LIMIT :limite OFFSET :pular")
                .param("status", status, Types.VARCHAR).param("modelo", modelo, Types.VARCHAR)
                .param("limite", limite).param("pular", pular)
                .query(Fila::integracao).list();
    }

    long contar(String status, String modelo) {
        return jdbc.sql("SELECT COUNT(*) FROM integracoes" + FILTRO)
                .param("status", status, Types.VARCHAR).param("modelo", modelo, Types.VARCHAR)
                .query(Long.class).single();
    }

    void gravarProcessamento(long id, Processamento p, LocalDateTime quando) {
        String motivos = p.motivos().isEmpty() ? null : String.join(SEPARADOR_DE_MOTIVOS, p.motivos());
        jdbc.sql("UPDATE integracoes SET status = ?, motivo_erro = ?, processado_em = ?, tentativas = tentativas + 1 WHERE id = ?")
                .params(p.status().name(), motivos, quando, id).update();
    }

    void corrigir(long id, Correcao c) {
        c.custo().ifPresent(v -> jdbc.sql("UPDATE integracoes SET custo = ? WHERE id = ?").params(v, id).update());
        c.situacaoVeiculo().ifPresent(v ->
                jdbc.sql("UPDATE integracoes SET situacao_veiculo = ? WHERE id = ?").params(v, id).update());
    }

    void devolver(long id) {
        jdbc.sql("UPDATE integracoes SET status = 'PENDENTE', motivo_erro = NULL, processado_em = NULL WHERE id = ?")
                .param(id).update();
    }

    Map<StatusIntegracao, Long> totais() {
        Map<StatusIntegracao, Long> totais = new EnumMap<>(StatusIntegracao.class);
        for (StatusIntegracao s : StatusIntegracao.values()) {
            totais.put(s, 0L);
        }
        jdbc.sql("SELECT status, COUNT(*) AS qtd FROM integracoes GROUP BY status")
                .query(rs -> {
                    totais.put(StatusIntegracao.valueOf(rs.getString("status")), rs.getLong("qtd"));
                });
        return totais;
    }

    /** Um item por motivo de cada registro com erro. */
    List<String> motivosDeErro() {
        return jdbc.sql("SELECT motivo_erro FROM integracoes WHERE status = 'ERRO'").query(String.class).list().stream()
                .flatMap(m -> List.of(m.split(SEPARADOR_DE_MOTIVOS)).stream()).toList();
    }

    Optional<Painel.Ultima> ultimaIntegrada() {
        return jdbc.sql("""
                SELECT vin, modelo, data_producao, hora_producao FROM integracoes
                 WHERE status = 'INTEGRADO'
                 ORDER BY data_producao DESC, hora_producao DESC, id DESC LIMIT 1""")
                .query((rs, i) -> new Painel.Ultima(rs.getString("vin"), rs.getString("modelo"),
                        rs.getObject("data_producao", LocalDate.class), rs.getObject("hora_producao", LocalTime.class)))
                .optional();
    }

    /** A coluna guarda 4 casas; 79000.0000 volta como 79000 (e não 7.9E+4). */
    private static BigDecimal custo(ResultSet rs) throws SQLException {
        BigDecimal n = rs.getBigDecimal("custo").stripTrailingZeros();
        return n.scale() < 0 ? n.setScale(0) : n;
    }

    private static Integracao integracao(ResultSet rs, int linha) throws SQLException {
        return new Integracao(rs.getLong("id"), rs.getString("ordem"), rs.getString("vin"), rs.getString("modelo"),
                rs.getInt("quantidade"), custo(rs), rs.getString("situacao_veiculo"),
                rs.getObject("data_producao", LocalDate.class), rs.getObject("hora_producao", LocalTime.class),
                StatusIntegracao.valueOf(rs.getString("status")), rs.getString("motivo_erro"), rs.getInt("tentativas"),
                rs.getObject("recebido_em", LocalDateTime.class), rs.getObject("processado_em", LocalDateTime.class));
    }
}
