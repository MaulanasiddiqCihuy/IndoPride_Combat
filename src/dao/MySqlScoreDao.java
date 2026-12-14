package dao;

import exception.DatabaseException;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.Score;

/** Implementasi {@link ScoreDao} untuk MySQL memakai JDBC dan PreparedStatement. */
public class MySqlScoreDao implements ScoreDao {
    private static final String SELECT = "SELECT s.id, s.user_id, u.username, u.display_name, s.hero, s.rounds, s.kills, "
            + "s.seconds, s.score, s.played_at FROM scores s JOIN users u ON u.id = s.user_id ";

    private static Score read(ResultSet rs) throws SQLException {
        Score s = new Score();
        s.id = rs.getInt("id");
        s.userId = rs.getInt("user_id");
        String dn = rs.getString("display_name");
        s.player = dn == null || dn.trim().isEmpty() ? rs.getString("username") : dn;
        s.hero = rs.getString("hero");
        s.rounds = rs.getInt("rounds");
        s.kills = rs.getInt("kills");
        s.seconds = rs.getInt("seconds");
        s.score = rs.getInt("score");
        s.when = String.valueOf(rs.getTimestamp("played_at"));
        return s;
    }

    @Override
    public Score findById(int id) throws DatabaseException {
        try (PreparedStatement ps = Database.connection().prepareStatement(SELECT + "WHERE s.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Gagal membaca skor. Pastikan MySQL di XAMPP menyala.", e);
        }
    }

    @Override
    public List<Score> findAll() throws DatabaseException {
        return top(Integer.MAX_VALUE);
    }

    /** Papan skor: urut skor tertinggi (skor memuat babak, kill, dan lama bertahan). */
    @Override
    public List<Score> top(int limit) throws DatabaseException {
        List<Score> l = new ArrayList<>();
        try (PreparedStatement ps = Database.connection().prepareStatement(
                SELECT + "ORDER BY s.score DESC, s.seconds DESC LIMIT ?")) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) l.add(read(rs));
            }
            return l;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal membaca papan skor. Pastikan MySQL di XAMPP menyala.", e);
        }
    }

    @Override
    public void insert(Score s) throws DatabaseException {
        try (PreparedStatement ps = Database.connection().prepareStatement(
                "INSERT INTO scores (user_id, hero, rounds, kills, seconds, score) VALUES (?,?,?,?,?,?)")) {
            ps.setInt(1, s.userId);
            ps.setString(2, s.hero);
            ps.setInt(3, s.rounds);
            ps.setInt(4, s.kills);
            ps.setInt(5, s.seconds);
            ps.setInt(6, s.score);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Gagal menyimpan skor. Pastikan MySQL di XAMPP menyala.", e);
        }
    }

    @Override
    public void delete(int id) throws DatabaseException {
        try (PreparedStatement ps = Database.connection().prepareStatement("DELETE FROM scores WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Gagal menghapus skor. Pastikan MySQL di XAMPP menyala.", e);
        }
    }

    @Override
    public int[] statsOf(int userId) throws DatabaseException {
        int[] r = new int[3];
        try (PreparedStatement ps = Database.connection().prepareStatement(
                "SELECT COALESCE(MAX(score),0), COALESCE(MAX(rounds),0), COUNT(*) FROM scores WHERE user_id = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    r[0] = rs.getInt(1);
                    r[1] = rs.getInt(2);
                    r[2] = rs.getInt(3);
                }
            }
            return r;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal membaca statistik. Pastikan MySQL di XAMPP menyala.", e);
        }
    }
}
