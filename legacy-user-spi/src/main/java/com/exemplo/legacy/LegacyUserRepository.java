package com.exemplo.legacy;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Todo o SQL do banco legado fica aqui. Se o seu schema for diferente,
 * só esta classe precisa mudar.
 */
public class LegacyUserRepository {

    private static final String COLUMNS = "id, login, email, nome, sobrenome, ativo";

    private final DataSource dataSource;

    public LegacyUserRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public Optional<LegacyUser> findByLogin(String login) {
        return findOne("SELECT " + COLUMNS + " FROM usuarios WHERE LOWER(login) = LOWER(?)", login);
    }

    public Optional<LegacyUser> findByEmail(String email) {
        return findOne("SELECT " + COLUMNS + " FROM usuarios WHERE LOWER(email) = LOWER(?)", email);
    }

    /** Busca por login, e-mail ou nome. {@code term} vazio lista todos. */
    public List<LegacyUser> search(String term, int first, int max) {
        String sql = "SELECT " + COLUMNS + " FROM usuarios"
                + " WHERE LOWER(login) LIKE ? OR LOWER(email) LIKE ?"
                + "    OR LOWER(nome || ' ' || COALESCE(sobrenome, '')) LIKE ?"
                + " ORDER BY login OFFSET ? LIMIT ?";
        String like = "%" + escapeLike(term == null ? "" : term.toLowerCase()) + "%";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            ps.setInt(4, Math.max(first, 0));
            ps.setInt(5, max < 0 ? 100 : max);
            List<LegacyUser> result = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new LegacyDbException("Erro ao pesquisar usuários no banco legado", e);
        }
    }

    public int count() {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM usuarios");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new LegacyDbException("Erro ao contar usuários no banco legado", e);
        }
    }

    public Optional<String> findPasswordHash(String login) {
        String sql = "SELECT senha_hash FROM usuarios WHERE LOWER(login) = LOWER(?)";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, login);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.ofNullable(rs.getString(1)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new LegacyDbException("Erro ao ler senha no banco legado", e);
        }
    }

    public void updatePasswordHash(String login, String newHash) {
        String sql = "UPDATE usuarios SET senha_hash = ?, senha_alterada_em = now()"
                + " WHERE LOWER(login) = LOWER(?)";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, newHash);
            ps.setString(2, login);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new LegacyDbException("Erro ao gravar senha no banco legado", e);
        }
    }

    public List<String> findRoleNames(long userId) {
        String sql = "SELECT p.nome FROM perfis p"
                + " JOIN usuario_perfis up ON up.perfil_id = p.id"
                + " WHERE up.usuario_id = ?";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            List<String> roles = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    roles.add(rs.getString(1));
                }
            }
            return roles;
        } catch (SQLException e) {
            throw new LegacyDbException("Erro ao ler perfis no banco legado", e);
        }
    }

    /** Usado pelo Admin Console para testar a conexão ao salvar a configuração. */
    public void ping() {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM usuarios LIMIT 1")) {
            ps.executeQuery().close();
        } catch (SQLException e) {
            throw new LegacyDbException("Não foi possível acessar a tabela usuarios: " + e.getMessage(), e);
        }
    }

    private Optional<LegacyUser> findOne(String sql, String param) {
        if (param == null || param.isBlank()) {
            return Optional.empty();
        }
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new LegacyDbException("Erro ao consultar usuário no banco legado", e);
        }
    }

    private static LegacyUser map(ResultSet rs) throws SQLException {
        return new LegacyUser(
                rs.getLong("id"),
                rs.getString("login"),
                rs.getString("email"),
                rs.getString("nome"),
                rs.getString("sobrenome"),
                rs.getBoolean("ativo"));
    }

    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    public static class LegacyDbException extends RuntimeException {
        public LegacyDbException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
