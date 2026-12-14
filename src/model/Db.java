package model;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Akses database MySQL / MariaDB (XAMPP). Database & tabel dibuat otomatis saat pertama jalan,
 * akun awal admin/admin dan cecep/123 juga dibuat otomatis.
 * Pengaturan koneksi: ~/.stickfighter/db.properties (dibuat otomatis, bisa diedit).
 * Butuh driver JDBC: mysql-connector-j.jar (tambahkan ke Libraries proyek).
 */
public final class Db {
    private Db() {
    }

    /** Satu baris akun. */
    public static final class User {
        public int id;
        public String username, role, displayName, bio, created;
        public byte[] avatar;

        public boolean isDeveloper() {
            return "DEV".equals(role);
        }

        public String shownName() {
            return displayName == null || displayName.trim().isEmpty() ? username : displayName;
        }
    }

    /** Satu baris papan skor. */
    public static final class Score {
        public String player, hero, when;
        public int rounds, kills, seconds, score;
    }

    private static Connection conn;
    public static String lastError = "";

    // ------------------------------------------------------------------ koneksi
    private static File cfgFile() {
        File d = new File(System.getProperty("user.home"), ".stickfighter");
        d.mkdirs();
        return new File(d, "db.properties");
    }

    private static Properties config() {
        Properties p = new Properties();
        p.setProperty("host", "localhost");
        p.setProperty("port", "3306");
        p.setProperty("database", "stickfighter");
        p.setProperty("user", "root");
        p.setProperty("password", "");
        File f = cfgFile();
        if (f.isFile()) {
            try (FileInputStream in = new FileInputStream(f)) {
                p.load(in);
            } catch (Exception ignored) {
            }
        } else {
            try (FileOutputStream out = new FileOutputStream(f)) {
                p.store(out, "Koneksi MySQL Stick Fighter (XAMPP bawaan: user root, password kosong)");
            } catch (Exception ignored) {
            }
        }
        return p;
    }

    /** Koneksi aktif (dibuat / disambung ulang bila perlu). Melempar SQLException dengan pesan yang jelas. */
    private static synchronized Connection conn() throws SQLException {
        try {
            if (conn != null && !conn.isClosed() && conn.isValid(2)) return conn;
        } catch (SQLException ignored) {
        }
        conn = null;
        Properties cfg = config();
        String host = cfg.getProperty("host", "localhost"), port = cfg.getProperty("port", "3306");
        String db = cfg.getProperty("database", "stickfighter").replaceAll("[^A-Za-z0-9_]", "");
        String user = cfg.getProperty("user", "root"), pass = cfg.getProperty("password", "");
        String opts = "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8"
                + "&connectTimeout=3000&socketTimeout=15000";
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver MySQL belum ada. Tambahkan mysql-connector-j.jar ke Libraries proyek.");
        }
        try (Connection c = DriverManager.getConnection("jdbc:mysql://" + host + ":" + port + "/" + opts, user, pass);
             Statement st = c.createStatement()) {
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + db + "` CHARACTER SET utf8mb4");
        } catch (SQLException e) {
            throw new SQLException("MySQL tidak terhubung (" + host + ":" + port + "). Nyalakan MySQL di XAMPP.", e);
        }
        Connection c = DriverManager.getConnection("jdbc:mysql://" + host + ":" + port + "/" + db + opts, user, pass);
        initSchema(c);
        conn = c;
        return c;
    }

    private static void initSchema(Connection c) throws SQLException {
        try (Statement st = c.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS users ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY,"
                    + "username VARCHAR(32) NOT NULL UNIQUE,"
                    + "password_hash CHAR(64) NOT NULL,"
                    + "role VARCHAR(10) NOT NULL DEFAULT 'PLAYER',"
                    + "display_name VARCHAR(40) NULL,"
                    + "bio VARCHAR(200) NULL,"
                    + "avatar MEDIUMBLOB NULL,"
                    + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS scores ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY,"
                    + "user_id INT NOT NULL,"
                    + "hero VARCHAR(40) NOT NULL,"
                    + "rounds INT NOT NULL,"
                    + "kills INT NOT NULL,"
                    + "seconds INT NOT NULL,"
                    + "score INT NOT NULL,"
                    + "played_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        }
        seed(c, "admin", "admin", "DEV", "Developer");
        seed(c, "cecep", "123", "PLAYER", "Cecep");
    }

    private static void seed(Connection c, String user, String pass, String role, String display) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM users WHERE username = ?")) {
            ps.setString(1, user);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return;
            }
        }
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO users (username, password_hash, role, display_name) VALUES (?,?,?,?)")) {
            ps.setString(1, user);
            ps.setString(2, hash(pass));
            ps.setString(3, role);
            ps.setString(4, display);
            ps.executeUpdate();
        }
    }

    public static String hash(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String fail(SQLException e) {
        lastError = e.getMessage() == null ? "Kesalahan database" : e.getMessage();
        return lastError;
    }

    // ------------------------------------------------------------------ akun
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

    /** Cek login. Mengembalikan akun, atau null (lihat lastError: kosong = username/password salah). */
    public static User authenticate(String username, String password) {
        lastError = "";
        try (PreparedStatement ps = conn().prepareStatement("SELECT * FROM users WHERE username = ? AND password_hash = ?")) {
            ps.setString(1, username.trim().toLowerCase());
            ps.setString(2, hash(password));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        } catch (SQLException e) {
            fail(e);
            return null;
        }
    }

    public static User getUser(int id) {
        try (PreparedStatement ps = conn().prepareStatement("SELECT * FROM users WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        } catch (SQLException e) {
            fail(e);
            return null;
        }
    }

    /** CREATE: daftar akun pemain baru. Mengembalikan null bila berhasil, atau pesan kesalahan. */
    public static String register(String username, String password) {
        username = username.trim().toLowerCase();
        if (!username.matches("[a-z0-9_]{3,20}")) return "USERNAME 3-20 HURUF/ANGKA";
        if (password.length() < 3) return "PASSWORD MINIMAL 3 KARAKTER";
        try {
            Connection c = conn();
            try (PreparedStatement ps = c.prepareStatement("SELECT id FROM users WHERE username = ?")) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return "USERNAME SUDAH DIPAKAI";
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO users (username, password_hash, role, display_name) VALUES (?,?, 'PLAYER', ?)")) {
                ps.setString(1, username);
                ps.setString(2, hash(password));
                ps.setString(3, username);
                ps.executeUpdate();
            }
            return null;
        } catch (SQLException e) {
            return fail(e);
        }
    }

    /** UPDATE: nama tampil & bio. */
    public static boolean updateProfile(int id, String display, String bio) {
        try (PreparedStatement ps = conn().prepareStatement("UPDATE users SET display_name = ?, bio = ? WHERE id = ?")) {
            ps.setString(1, display);
            ps.setString(2, bio);
            ps.setInt(3, id);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            fail(e);
            return false;
        }
    }

    /** UPDATE: foto profil (PNG). */
    public static boolean updateAvatar(int id, byte[] png) {
        try (PreparedStatement ps = conn().prepareStatement("UPDATE users SET avatar = ? WHERE id = ?")) {
            ps.setBytes(1, png);
            ps.setInt(2, id);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            fail(e);
            return false;
        }
    }

    public static boolean changePassword(int id, String newPass) {
        try (PreparedStatement ps = conn().prepareStatement("UPDATE users SET password_hash = ? WHERE id = ?")) {
            ps.setString(1, hash(newPass));
            ps.setInt(2, id);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            fail(e);
            return false;
        }
    }

    /** DELETE: hapus akun (skor ikut terhapus). */
    public static boolean deleteUser(int id) {
        try (PreparedStatement ps = conn().prepareStatement("DELETE FROM users WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            fail(e);
            return false;
        }
    }

    // ------------------------------------------------------------------ skor
    public static boolean saveScore(int userId, String hero, int rounds, int kills, int seconds, int score) {
        try (PreparedStatement ps = conn().prepareStatement(
                "INSERT INTO scores (user_id, hero, rounds, kills, seconds, score) VALUES (?,?,?,?,?,?)")) {
            ps.setInt(1, userId);
            ps.setString(2, hero);
            ps.setInt(3, rounds);
            ps.setInt(4, kills);
            ps.setInt(5, seconds);
            ps.setInt(6, score);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            fail(e);
            return false;
        }
    }

    /** Papan skor: urut skor tertinggi (skor memuat babak, kill, dan lama bertahan). Mengembalikan null bila gagal. */
    public static List<Score> topScores(int limit) {
        List<Score> l = new ArrayList<>();
        String sql = "SELECT u.username, u.display_name, s.hero, s.rounds, s.kills, s.seconds, s.score, s.played_at "
                + "FROM scores s JOIN users u ON u.id = s.user_id "
                + "ORDER BY s.score DESC, s.seconds DESC LIMIT ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Score s = new Score();
                    String dn = rs.getString("display_name");
                    s.player = dn == null || dn.trim().isEmpty() ? rs.getString("username") : dn;
                    s.hero = rs.getString("hero");
                    s.rounds = rs.getInt("rounds");
                    s.kills = rs.getInt("kills");
                    s.seconds = rs.getInt("seconds");
                    s.score = rs.getInt("score");
                    s.when = String.valueOf(rs.getTimestamp("played_at"));
                    l.add(s);
                }
            }
            return l;
        } catch (SQLException e) {
            fail(e);
            return null;
        }
    }

    /** {skor terbaik, babak terjauh, jumlah main} milik satu akun. */
    public static int[] userStats(int userId) {
        int[] r = new int[3];
        try (PreparedStatement ps = conn().prepareStatement(
                "SELECT COALESCE(MAX(score),0), COALESCE(MAX(rounds),0), COUNT(*) FROM scores WHERE user_id = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    r[0] = rs.getInt(1);
                    r[1] = rs.getInt(2);
                    r[2] = rs.getInt(3);
                }
            }
        } catch (SQLException e) {
            fail(e);
        }
        return r;
    }
}
