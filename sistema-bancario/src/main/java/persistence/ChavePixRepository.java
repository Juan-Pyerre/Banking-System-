package persistence;

import domain.BancoException;
import domain.ChavePix;
import domain.TipoChavePix;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Todo o SQL das chaves Pix. */
public class ChavePixRepository {
    private static final String COLUNAS = "id, conta_id, tipo, valor, criada_em";
    private final ConexaoJdbc conexao;

    public ChavePixRepository(ConexaoJdbc conexao) { this.conexao = conexao; }

    /** @return a chave criada, ou empty se o valor já existe (restrição UNIQUE) */
    public Optional<ChavePix> inserir(int contaId, TipoChavePix tipo, String valor) {
        LocalDateTime agora = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
        try (Connection c = conexao.abrir();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO chave_pix (conta_id, tipo, valor, criada_em) VALUES (?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, contaId);
            ps.setString(2, tipo.name());
            ps.setString(3, valor);
            ps.setTimestamp(4, Timestamp.valueOf(agora));
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                k.next();
                return Optional.of(new ChavePix(k.getInt(1), contaId, tipo, valor, agora));
            }
        } catch (SQLException e) {
            if (e.getSQLState() != null && e.getSQLState().startsWith("23")) return Optional.empty();
            throw new BancoException.FalhaDePersistencia("Erro ao salvar a chave Pix: " + e.getMessage(), e);
        }
    }

    public List<ChavePix> listarPorConta(int contaId) {
        try (Connection c = conexao.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLUNAS + " FROM chave_pix WHERE conta_id = ? ORDER BY id")) {
            ps.setInt(1, contaId);
            try (ResultSet rs = ps.executeQuery()) {
                List<ChavePix> lista = new ArrayList<>();
                while (rs.next()) lista.add(mapear(rs));
                return lista;
            }
        } catch (SQLException e) {
            throw new BancoException.FalhaDePersistencia("Erro ao listar as chaves Pix: " + e.getMessage(), e);
        }
    }

    public Optional<ChavePix> buscarPorValor(String valor) {
        try (Connection c = conexao.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLUNAS + " FROM chave_pix WHERE valor = ?")) {
            ps.setString(1, valor);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new BancoException.FalhaDePersistencia("Erro ao buscar a chave Pix: " + e.getMessage(), e);
        }
    }

    public void remover(int id) {
        try (Connection c = conexao.abrir(); PreparedStatement ps = c.prepareStatement("DELETE FROM chave_pix WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new BancoException.FalhaDePersistencia("Erro ao remover a chave Pix: " + e.getMessage(), e);
        }
    }

    private static ChavePix mapear(ResultSet rs) throws SQLException {
        return new ChavePix(rs.getInt("id"), rs.getInt("conta_id"), TipoChavePix.valueOf(rs.getString("tipo")),
                rs.getString("valor"), rs.getTimestamp("criada_em").toLocalDateTime());
    }
}
