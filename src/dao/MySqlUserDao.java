package dao;

import exception.DatabaseException;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.User;

/** Implementasi {@link UserDao} untuk MySQL memakai JDBC dan PreparedStatement. */
public class MySqlUserDao implements UserDao {

    private static User read(ResultSet rs) throws SQLException {
        User u = new User();
        u.id = rs.getInt("id");
        u.username = rs.getString("username");
        u.role = rs.getString("role");
        u.displayName = rs.getString("display_name");
        u.bio = rs.getString("bio");
        u.avatar = rs.getBytes("avatar");
        u.created = String.valueOf(rs.getTimestamp("created_at"));
        return u;
    }

    private static DatabaseException fail(String what, SQLException e) {
        return new DatabaseException("Gagal " + what + ". Pastikan MySQL di XAMPP menyala.", e);
    }

    private User one(String sql, Object... args) throws DatabaseException {
        try (PreparedStatement ps = Database.connection().prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        } catch (SQLException e) {
            throw fail("membaca akun", e);
        }
    }

    @Override
    public User findById(int id) throws DatabaseException {
        return one("SELECT * FROM users WHERE id = ?", id);
    }

    @Override
    public User findByUsername(String username) throws DatabaseException {
        return one("SELECT * FROM users WHERE username = ?", username);
    }

    @Override
    public User findByCredentials(String username, String passwordHash) throws DatabaseException {
        return one("SELECT * FROM users WHERE username = ? AND password_hash = ?", username, passwordHash);
    }

    @Override
    public List<User> findAll() throws DatabaseException {
        List<User> l = new ArrayList<>();
        try (PreparedStatement ps = Database.connection().prepareStatement("SELECT * FROM users ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) l.add(read(rs));
            return l;
        } catch (SQLException e) {
            throw fail("membaca daftar akun", e);
        }
    }

    /** CREATE: akun pemain baru (role PLAYER). Isi {@code passwordHash}, bukan password asli. */
    @Override
    public void insert(User u) throws DatabaseException {
        try (PreparedStatement ps = Database.connection().prepareStatement(
                "INSERT INTO users (username, password_hash, role, display_name) VALUES (?,?, 'PLAYER', ?)")) {
            ps.setString(1, u.username);
            ps.setString(2, u.passwordHash);
            ps.setString(3, u.displayName == null ? u.username : u.displayName);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("menyimpan akun", e);
        }
    }

    @Override
    public void updateProfile(int id, String displayName, String bio) throws DatabaseException {
        exec("UPDATE users SET display_name = ?, bio = ? WHERE id = ?", displayName, bio, id);
    }

    @Override
    public void updateAvatar(int id, byte[] png) throws DatabaseException {
        exec("UPDATE users SET avatar = ? WHERE id = ?", png, id);
    }

    @Override
    public void updatePassword(int id, String passwordHash) throws DatabaseException {
        exec("UPDATE users SET password_hash = ? WHERE id = ?", passwordHash, id);
    }

    /** DELETE: hapus akun (skor ikut terhapus lewat ON DELETE CASCADE). */
    @Override
    public void delete(int id) throws DatabaseException {
        exec("DELETE FROM users WHERE id = ?", id);
    }

    private void exec(String sql, Object... args) throws DatabaseException {
        try (PreparedStatement ps = Database.connection().prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("menyimpan perubahan akun", e);
        }
    }
}
