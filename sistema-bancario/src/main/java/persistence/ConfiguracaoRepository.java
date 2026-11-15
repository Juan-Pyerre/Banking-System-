package persistence;

import domain.BancoException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** Pares chave/valor guardados no banco: senha do administrador (hash), tema escolhido etc. */
public class ConfiguracaoRepository {
    private final ConexaoJdbc conexao;

    public ConfiguracaoRepository(ConexaoJdbc conexao) { this.conexao = conexao; }

    public Optional<String> ler(String chave) {
        try (Connection c = conexao.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT valor FROM configuracao WHERE chave = ?")) {
            ps.setString(1, chave);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getString(1)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new BancoException.FalhaDePersistencia("Não foi possível ler a configuração \"" + chave + "\": " + e.getMessage(), e);
        }
    }

    public void gravar(String chave, String valor) {
        try (Connection c = conexao.abrir();
             PreparedStatement ps = c.prepareStatement("MERGE INTO configuracao (chave, valor) KEY (chave) VALUES (?, ?)")) {
            ps.setString(1, chave);
            ps.setString(2, valor);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new BancoException.FalhaDePersistencia("Não foi possível salvar a configuração \"" + chave + "\": " + e.getMessage(), e);
        }
    }
}
