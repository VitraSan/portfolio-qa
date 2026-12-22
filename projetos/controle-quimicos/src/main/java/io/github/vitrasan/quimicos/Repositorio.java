package io.github.vitrasan.quimicos;

import io.github.vitrasan.quimicos.dominio.FechamentoAutomatico.Consumo;
import io.github.vitrasan.quimicos.dominio.Local;
import io.github.vitrasan.quimicos.dominio.Lote;
import io.github.vitrasan.quimicos.dominio.Movimentacao;
import io.github.vitrasan.quimicos.dominio.Produto;
import io.github.vitrasan.quimicos.dominio.Requisicao;
import io.github.vitrasan.quimicos.dominio.StatusRequisicao;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/** Todo o SQL do sistema. Valores sempre por parâmetro. */
@Repository
public class Repositorio {

    /** Quantas requisições a lista devolve por vez. */
    public static final int PAGINA = 100;

    private static final String REQUISICAO_COM_PRODUTO = """
            SELECT r.*, p.codigo, p.descricao, p.unidade
              FROM requisicoes r JOIN produtos p ON p.id = r.produto_id
            """;

    private final JdbcClient jdbc;

    Repositorio(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Produto> produtos() {
        return jdbc.sql("SELECT * FROM produtos ORDER BY codigo").query(Repositorio::produto).list();
    }

    public Optional<Produto> produto(long id) {
        return jdbc.sql("SELECT * FROM produtos WHERE id = ?").param(id).query(Repositorio::produto).optional();
    }

    public List<Lote> lotes(long produtoId) {
        return jdbc.sql("SELECT * FROM lotes WHERE produto_id = ? ORDER BY validade, lote").param(produtoId)
                .query(Repositorio::lote).list();
    }

    public Optional<Lote> lote(long produtoId, String lote, String local) {
        return jdbc.sql("SELECT * FROM lotes WHERE produto_id = ? AND lote = ? AND local = ?")
                .params(produtoId, lote, local).query(Repositorio::lote).optional();
    }

    /** Uma página, da mais nova para a mais antiga. A seguinte começa antes do último id recebido (BUG-004). */
    public List<DetalheRequisicao> requisicoes(String status, long antesDe) {
        String filtro = status == null ? "" : " AND r.status = :status";
        var consulta = jdbc.sql(REQUISICAO_COM_PRODUTO + " WHERE r.id < :antesDe" + filtro + " ORDER BY r.id DESC LIMIT :limite")
                .param("antesDe", antesDe).param("limite", PAGINA);
        return (status == null ? consulta : consulta.param("status", status)).query(Repositorio::detalhe).list();
    }

    public Optional<DetalheRequisicao> requisicao(long id) {
        return jdbc.sql(REQUISICAO_COM_PRODUTO + " WHERE r.id = ?").param(id).query(Repositorio::detalhe).optional();
    }

    /**
     * Pendentes que alguma entrega pode fechar. Trava as linhas até o fim da transação, para duas rodadas simultâneas
     * não usarem a mesma entrega. As outras ficam livres: travar todas punha as consultas em fila (BUG-005).
     */
    List<Requisicao> pendentesParaFechar() {
        return jdbc.sql("""
                SELECT * FROM requisicoes WHERE status = 'PENDENTE' AND produto_id IN (
                    SELECT produto_id FROM movimentacoes WHERE consumido < quantidade AND local_destino = ?)
                 ORDER BY id FOR UPDATE""").param(Local.PRODUCAO)
                .query((rs, i) -> new Requisicao(rs.getLong("id"), rs.getLong("produto_id"), quantidade(rs, "quantidade"),
                        StatusRequisicao.valueOf(rs.getString("status")), dataHora(rs, "criada_em")))
                .list();
    }

    List<Movimentacao> movimentacoesComSobra() {
        return jdbc.sql("SELECT * FROM movimentacoes WHERE consumido < quantidade ORDER BY id")
                .query((rs, i) -> new Movimentacao(rs.getLong("id"), rs.getLong("produto_id"), quantidade(rs, "quantidade"),
                        quantidade(rs, "consumido"), rs.getString("local_destino"), dataHora(rs, "data")))
                .list();
    }

    long inserirRequisicao(long produtoId, BigDecimal quantidade, String solicitante, String setor, LocalDateTime quando) {
        GeneratedKeyHolder chave = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO requisicoes (produto_id, quantidade, solicitante, setor, criada_em) VALUES (?, ?, ?, ?, ?)")
                .params(produtoId, quantidade, solicitante, setor, quando).update(chave, "id");
        return chave.getKeyAs(Long.class);
    }

    void atender(long id, LocalDateTime quando) {
        jdbc.sql("UPDATE requisicoes SET status = 'ATENDIDA', atendida_em = ? WHERE id = ?").params(quando, id).update();
    }

    /** Falso se a requisição deixou de estar pendente nesse meio-tempo. */
    boolean cancelar(long id, String motivo, LocalDateTime quando) {
        return jdbc.sql("""
                UPDATE requisicoes SET status = 'CANCELADA', cancelada_em = ?, motivo_cancelamento = ?
                 WHERE id = ? AND status = 'PENDENTE'""").params(quando, motivo, id).update() == 1;
    }

    /** Falso se o saldo não cobre a quantidade. */
    boolean baixarSaldo(long loteId, BigDecimal quantidade) {
        return jdbc.sql("UPDATE lotes SET saldo = saldo - :q WHERE id = :id AND saldo >= :q")
                .param("q", quantidade).param("id", loteId).update() == 1;
    }

    void inserirMovimentacao(Lote origem, BigDecimal quantidade, String destino, LocalDateTime quando) {
        jdbc.sql("""
                INSERT INTO movimentacoes (produto_id, lote, quantidade, local_origem, local_destino, data)
                VALUES (?, ?, ?, ?, ?, ?)""")
                .params(origem.produtoId(), origem.lote(), quantidade, origem.local(), destino, quando).update();
    }

    void consumir(Consumo c) {
        jdbc.sql("UPDATE movimentacoes SET consumido = consumido + ? WHERE id = ?")
                .params(c.quantidade(), c.movimentacaoId()).update();
    }

    private static Produto produto(ResultSet rs, int linha) throws SQLException {
        return new Produto(rs.getLong("id"), rs.getString("codigo"), rs.getString("descricao"), rs.getString("unidade"));
    }

    private static Lote lote(ResultSet rs, int linha) throws SQLException {
        return new Lote(rs.getLong("id"), rs.getLong("produto_id"), rs.getString("lote"),
                rs.getObject("validade", LocalDate.class), quantidade(rs, "saldo"), rs.getString("local"));
    }

    private static DetalheRequisicao detalhe(ResultSet rs, int linha) throws SQLException {
        return new DetalheRequisicao(rs.getLong("id"), rs.getLong("produto_id"), rs.getString("codigo"),
                rs.getString("descricao"), rs.getString("unidade"), quantidade(rs, "quantidade"),
                rs.getString("solicitante"), rs.getString("setor"), StatusRequisicao.valueOf(rs.getString("status")),
                dataHora(rs, "criada_em"), dataHora(rs, "atendida_em"), dataHora(rs, "cancelada_em"),
                rs.getString("motivo_cancelamento"));
    }

    private static LocalDateTime dataHora(ResultSet rs, String coluna) throws SQLException {
        return rs.getObject(coluna, LocalDateTime.class);
    }

    /** A coluna guarda 3 casas; 5.000 volta como 5 (e 50.000 como 50, não 5E+1). */
    private static BigDecimal quantidade(ResultSet rs, String coluna) throws SQLException {
        BigDecimal n = rs.getBigDecimal(coluna).stripTrailingZeros();
        return n.scale() < 0 ? n.setScale(0) : n;
    }
}
