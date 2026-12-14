package dao;

import exception.DatabaseException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import logic.PasswordHasher;
import util.AppLog;

/**
 * Koneksi MySQL / MariaDB (XAMPP). Database dan tabel dibuat otomatis saat pertama jalan
 * (isinya sama dengan db/schema.sql); akun awal admin/admin dan cecep/123 juga dibuat otomatis.
 * Pengaturan koneksi: ~/.stickfighter/db.properties (dibuat otomatis, bisa diedit).
 * Butuh driver JDBC: mysql-connector-j.jar.
 *
 * <p>ATRIBUSI AI (Claude): kode koneksi dipindah dari Db.java dan diubah agar melempar
 * DatabaseException (bukan menyimpan pesan di variabel statis).</p>
 */
public final class Database {
    private static Connection conn;

    private Database() {
    }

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
            } catch (IOException e) {
                AppLog.warn("Gagal membaca db.properties, memakai pengaturan bawaan", e);
            }
        } else {
            try (FileOutputStream out = new FileOutputStream(f)) {
                p.store(out, "Koneksi MySQL Indopride Combat (XAMPP bawaan: user root, password kosong)");
            } catch (IOException e) {
                AppLog.warn("Gagal membuat db.properties", e);
            }
        }
        return p;
    }

    /** Koneksi aktif (dibuat / disambung ulang bila perlu). */
    public static synchronized Connection connection() throws DatabaseException {
        try {
            if (conn != null && !conn.isClosed() && conn.isValid(2)) return conn;
        } catch (SQLException e) {
            AppLog.warn("Koneksi lama tidak valid, membuat koneksi baru", e);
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
            throw new DatabaseException("Driver MySQL belum ada. Tambahkan mysql-connector-j.jar ke Libraries proyek.", e);
        }
        try (Connection c = DriverManager.getConnection("jdbc:mysql://" + host + ":" + port + "/" + opts, user, pass);
             Statement st = c.createStatement()) {
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + db + "` CHARACTER SET utf8mb4");
        } catch (SQLException e) {
            throw new DatabaseException("MySQL tidak terhubung (" + host + ":" + port + "). Nyalakan MySQL di XAMPP.", e);
        }
        try {
            Connection c = DriverManager.getConnection("jdbc:mysql://" + host + ":" + port + "/" + db + opts, user, pass);
            initSchema(c);
            conn = c;
            return c;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal menyiapkan database. Pastikan MySQL di XAMPP menyala.", e);
        }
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
            ps.setString(2, PasswordHasher.hash(pass));
            ps.setString(3, role);
            ps.setString(4, display);
            ps.executeUpdate();
        }
    }
}
