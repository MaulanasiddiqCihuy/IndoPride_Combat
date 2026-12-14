-- Skrip pembuatan database Indopride Combat (MySQL / MariaDB, mis. XAMPP).
-- Aplikasi juga membuat isi yang sama otomatis saat pertama jalan (dao.Database), skrip ini untuk
-- pembuatan manual / bukti rancangan tabel.
--
-- Cara pakai: mysql -u root < db/schema.sql

CREATE DATABASE IF NOT EXISTS `stickfighter` CHARACTER SET utf8mb4;
USE `stickfighter`;

CREATE TABLE IF NOT EXISTS users (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(32) NOT NULL UNIQUE,
    password_hash CHAR(64)    NOT NULL,                -- SHA-256 heksadesimal, bukan password asli
    role          VARCHAR(10) NOT NULL DEFAULT 'PLAYER', -- PLAYER atau DEV
    display_name  VARCHAR(40) NULL,
    bio           VARCHAR(200) NULL,
    avatar        MEDIUMBLOB  NULL,
    created_at    TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS scores (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    user_id   INT         NOT NULL,
    hero      VARCHAR(40) NOT NULL,
    rounds    INT         NOT NULL,
    kills     INT         NOT NULL,
    seconds   INT         NOT NULL,
    score     INT         NOT NULL,
    played_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Data contoh. Password disimpan sebagai hash SHA-256:
--   admin / admin  (role DEV: semua karakter dan babak terbuka)
--   cecep / 123    (pemain biasa)
INSERT IGNORE INTO users (username, password_hash, role, display_name) VALUES
    ('admin', '8c6976e5b5410415bde908bd4dee15dfb167a9c873fc4bb8a81f6f2ab448a918', 'DEV', 'Developer'),
    ('cecep', 'a665a45920422f9d417e4867efdc4fb8a04a1f3fff1fa07e998e86f7f7a27ae3', 'PLAYER', 'Cecep');

-- Skor contoh (jalankan bagian ini sekali saja, bila dijalankan ulang skornya akan dobel).
INSERT INTO scores (user_id, hero, rounds, kills, seconds, score) VALUES
    ((SELECT id FROM users WHERE username = 'admin'), 'MULYONO', 5, 42, 273, 1193),
    ((SELECT id FROM users WHERE username = 'cecep'), 'MEGACHAN', 3, 19, 150, 575);
