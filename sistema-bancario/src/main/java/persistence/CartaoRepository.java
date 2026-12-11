package persistence;

import domain.BancoException;
import domain.CartaoVirtual;
import domain.DadosCartao;
import domain.StatusCartao;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Todo o SQL dos cartões virtuais. O gasto do mês é calculado a partir das transações COMPRA_CARTAO. */
public class CartaoRepository {
    private static final String COLUNAS = "id, conta_id, apelido, numero, cvv, validade, limite_mensal, status, criado_em";
    private final ConexaoJdbc conexao;

    public CartaoRepository(ConexaoJdbc conexao) { this.conexao = conexao; }

    public CartaoVirtual inserir(int contaId, String apelido, String numero, String cvv, YearMonth validade, BigDecimal limite) {
        LocalDateTime agora = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
        try (Connection c = conexao.abrir();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO cartao_virtual (conta_id, apelido, numero, cvv, validade, limite_mensal, status, criado_em) VALUES (?,?,?,?,?,?,?,?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, contaId);
            ps.setString(2, apelido);
            ps.setString(3, numero);
            ps.setString(4, cvv);
            ps.setString(5, validade.toString());
            ps.setBigDecimal(6, limite);
            ps.setString(7, StatusCartao.ATIVO.name());
            ps.setTimestamp(8, Timestamp.valueOf(agora));
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                k.next();
                return new CartaoVirtual(k.getInt(1), contaId, apelido, numero.substring(12), validade, limite,
                        BigDecimal.ZERO.setScale(2), StatusCartao.ATIVO, agora);
            }
        } catch (SQLException e) {
            throw new BancoException.FalhaDePersistencia("Erro ao salvar o cartão: " + e.getMessage(), e);
        }
    }

    public Optional<CartaoVirtual> buscar(int id) {
        try (Connection c = conexao.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLUNAS + " FROM cartao_virtual WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(c, rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new BancoException.FalhaDePersistencia("Erro ao buscar o cartão: " + e.getMessage(), e);
        }
    }

    public List<CartaoVirtual> listarPorConta(int contaId) {
        try (Connection c = conexao.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLUNAS + " FROM cartao_virtual WHERE conta_id = ? ORDER BY id")) {
            ps.setInt(1, contaId);
            try (ResultSet rs = ps.executeQuery()) {
                List<CartaoVirtual> lista = new ArrayList<>();
                while (rs.next()) lista.add(mapear(c, rs));
                return lista;
            }
        } catch (SQLException e) {
            throw new BancoException.FalhaDePersistencia("Erro ao listar os cartões: " + e.getMessage(), e);
        }
    }

    public Optional<DadosCartao> lerDados(int id) {
        try (Connection c = conexao.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT numero, cvv, validade FROM cartao_virtual WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                String n = rs.getString("numero");
                YearMonth v = YearMonth.parse(rs.getString("validade"));
                String formatado = n.substring(0, 4) + " " + n.substring(4, 8) + " " + n.substring(8, 12) + " " + n.substring(12);
                return Optional.of(new DadosCartao(n, formatado, rs.getString("cvv"),
                        String.format("%02d/%02d", v.getMonthValue(), v.getYear() % 100)));
            }
        } catch (SQLException e) {
            throw new BancoException.FalhaDePersistencia("Erro ao ler os dados do cartão: " + e.getMessage(), e);
        }
    }

    public boolean numeroExiste(String numero) {
        try (Connection c = conexao.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM cartao_virtual WHERE numero = ?")) {
            ps.setString(1, numero);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new BancoException.FalhaDePersistencia("Erro ao verificar o número do cartão: " + e.getMessage(), e);
        }
    }

    public void atualizarStatus(int id, StatusCartao status) {
        executar("UPDATE cartao_virtual SET status = ? WHERE id = ?", status.name(), id);
    }

    public void atualizarLimite(int id, BigDecimal limite) {
        executar("UPDATE cartao_virtual SET limite_mensal = ? WHERE id = ?", limite, id);
    }

    private void executar(String sql, Object valor, int id) {
        try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, valor);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new BancoException.FalhaDePersistencia("Erro ao atualizar o cartão: " + e.getMessage(), e);
        }
    }

    /** Compras do mês menos os estornos dessas compras. */
    private BigDecimal gastoNoMes(Connection c, int cartaoId, YearMonth mes) throws SQLException {
        Timestamp inicio = Timestamp.valueOf(mes.atDay(1).atStartOfDay());
        Timestamp fim = Timestamp.valueOf(mes.plusMonths(1).atDay(1).atStartOfDay());
        BigDecimal compras;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COALESCE(SUM(valor), 0) FROM transacao WHERE cartao_id = ? AND tipo = 'COMPRA_CARTAO' AND data_hora >= ? AND data_hora < ?")) {
            ps.setInt(1, cartaoId); ps.setTimestamp(2, inicio); ps.setTimestamp(3, fim);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); compras = rs.getBigDecimal(1); }
        }
        BigDecimal estornos;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COALESCE(SUM(e.valor), 0) FROM transacao e JOIN transacao o ON e.protocolo_relacionado = o.protocolo "
                        + "WHERE o.cartao_id = ? AND o.tipo = 'COMPRA_CARTAO' AND e.tipo = 'ESTORNO_CREDITO' AND o.data_hora >= ? AND o.data_hora < ?")) {
            ps.setInt(1, cartaoId); ps.setTimestamp(2, inicio); ps.setTimestamp(3, fim);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); estornos = rs.getBigDecimal(1); }
        }
        return compras.subtract(estornos).max(BigDecimal.ZERO).setScale(2);
    }

    private CartaoVirtual mapear(Connection c, ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String numero = rs.getString("numero");
        return new CartaoVirtual(id, rs.getInt("conta_id"), rs.getString("apelido"), numero.substring(12),
                YearMonth.parse(rs.getString("validade")), rs.getBigDecimal("limite_mensal"),
                gastoNoMes(c, id, YearMonth.now()), StatusCartao.valueOf(rs.getString("status")),
                rs.getTimestamp("criado_em").toLocalDateTime());
    }
}
