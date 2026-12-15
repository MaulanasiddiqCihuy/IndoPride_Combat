<div align="center">

# ⚔️ IndoPride Combat

**Game fighting 2D bernuansa Nusantara, dibangun dengan Java Swing + Java2D**

![Java](https://img.shields.io/badge/Java-17%2B-orange)
![UI](https://img.shields.io/badge/UI-Swing%20%2F%20Java2D-1f898b)
![DB](https://img.shields.io/badge/Database-MySQL-4479A1)
![Test](https://img.shields.io/badge/Test-JUnit%205-25A162)

*Proyek Mandiri PBO II · Semester Ganjil 2026/2027*
*D-4 Teknologi Rekayasa Perangkat Lunak, Politeknik Negeri Medan*

**Maulana Siddiq Al-Husein** · 2505181022 · TRPL-3B

![Lobi](docs/screenshots/menu.png)

</div>

---

## 📖 1. Deskripsi

**IndoPride Combat** adalah game pertarungan 2D. Pemain memilih satu dari tujuh karakter dengan tiga skill khas, lalu bertarung melawan komputer, teman di satu laptop, atau gelombang tikus yang datang tanpa henti.

Game ini dibuat untuk pemain yang ingin hiburan singkat dengan kontrol sederhana, tetapi tetap punya strategi: kapan memblok, kapan menyimpan energi, dan peningkatan apa yang dipilih di antara babak.

Seluruh permainan digambar dengan **Java2D** tanpa game engine. Akun dan papan skor tersimpan di **MySQL**, sedangkan permainan mode Bertahan bisa **disimpan dan dilanjutkan** lewat berkas.

## ✨ 2. Fitur

### 🎮 Mode Permainan
| Mode | Isi |
|---|---|
| 🤖 **VS Computer** | Lawan AI dengan 4 tingkat: Mudah, Sedang, Sulit, Ahli |
| 👥 **1 vs 1** | Dua pemain di satu keyboard |
| 🥋 **Latihan** | Mencoba jurus karakter |
| 🗺️ **Petualangan** | Menjelajahi peta, mengalahkan bos tikus, mendapat EXP + Karakter |
| 🛡️ **Bertahan** | Gelombang tanpa akhir, pilih 1 dari 3 peningkatan tiap babak (dibuka dari Papan Skor) |

### 🧑‍🤝‍🧑 Karakter dan Skill
| Karakter | Skill 1 | Skill 2 | Skill 3 |
|---|---|---|---|
| Mamang Gufron | Semut Raksasa | Laser Bidadari | Babi Hutan |
| Mulyono | Hujan Jalan Tol | Makan Nasi | Podium Rakyat |
| Megachan | Banteng Seruduk | Pulau Jatuh | Teriak Rakyat |
| FUF4F4 | Cairan Asam | Hakim Palu | Pengejar Musuh |
| DR T1RT4 | Hantaman Raksasa | Semburan Cairan | Mode Raksasa |
| Kang DM | Laser HP | Barak Tentara | Hujan Cangcut |
| Paroro | Pohon Sawit | Teriakan Gelombang | Mobil MBG |

### 🏆 Akun dan Data
- Daftar, masuk, ubah nama, bio, foto, dan kata sandi, serta hapus akun.
- Kata sandi disimpan dalam bentuk hash, bukan teks asli.
- Papan skor dengan satu skor terbaik per pemain, bisa diekspor ke **TXT/CSV** di latar belakang.
- Simpan dan lanjutkan mode Bertahan (**ESC** lalu **S**, lanjutkan dengan **L**). Simpanan hanya bisa dipakai sekali.
- Pengaturan kesulitan, volume, bahasa, dan tombol.

### 🖼️ Tampilan
| Pilih Karakter | Pertarungan |
|---|---|
| ![Pilih karakter](docs/screenshots/pilih-karakter.png) | ![Pertarungan](docs/screenshots/pertarungan.png) |

![Mode Bertahan](docs/screenshots/mode-bertahan.png)

## 🚀 3. Cara Menjalankan

### Prasyarat
- JDK 17 atau lebih baru
- MySQL (misalnya lewat XAMPP)
- `mysql-connector-j` di Libraries proyek
- `junit-platform-console-standalone` untuk menjalankan uji

### Langkah
1. Nyalakan **MySQL** di XAMPP.
2. Buka proyek di **NetBeans**, pastikan kedua JAR ada di Libraries.
3. **Clean and Build**, lalu **Run** (kelas utama: `main.Main`).

Database `stickfighter` beserta tabel `users` dan `scores` dibuat otomatis saat pertama kali tersambung. Skrip SQL juga tersedia di folder `db/`.

Pengaturan koneksi ada di `~/.stickfighter/db.properties` (bawaan: `localhost:3306`, pengguna `root`, tanpa kata sandi).

### Akun Contoh
| Pengguna | Kata sandi | Peran |
|---|---|---|
| `admin` | `admin` | Developer |
| `cecep` | `123` | Pemain |

### 🕹️ Kontrol Bawaan
| Aksi | Pemain 1 | Pemain 2 |
|---|---|---|
| Gerak, lompat, jongkok | W A S D | Tombol panah |
| Pukul / tendang | F / X | NumPad |
| Skill 1, 2, 3 | G / H / T | NumPad |
| Blok / lari | R / Shift | NumPad / Ctrl |

Tombol dapat diubah di menu **Pengaturan**.

## 🗂️ 4. Struktur Paket

| Paket | Isi |
|---|---|
| `main` | Titik masuk dan perpindahan layar |
| `model` | Data: `CharacterData`, `User`, `Score`, `Adventure`, `Settings`, `Progress` |
| `entity` | Objek permainan: `GameObject`, `Fighter`, `Projectile`, `SkillSet`, AI |
| `logic` | Aturan yang bisa diuji: skor, level, tabrakan, validasi, ekspor, simpanan |
| `dao` | `Dao<T>`, `UserDao`, `ScoreDao` (JDBC + `PreparedStatement`) |
| `controller` | Alur akun, profil, skor, dan input pemain |
| `ui` | Layar menu (Swing) |
| `game` | Arena, game loop, dan efek gambar |
| `exception` | `GameException` dan 4 turunannya |
| `assets` | Pemuat gambar, animasi, dan suara |
| `util` | Pencatat log |

📐 Diagram kelas: [docs/class-diagram.md](docs/class-diagram.md)

### 🧩 Konsep PBO yang Diterapkan
| Konsep | Penerapan |
|---|---|
| Abstract class | `GameObject`, `Projectile`, `ScreenPanel` |
| Interface | `SkillSet`, `Dao<T>`, `UserDao`, `ScoreDao` |
| Polimorfisme | Tiap proyektil punya `update` dan `draw` sendiri, tiap karakter punya `SkillSet` sendiri |
| Generic & Collection | `Dao<T>`, `List<Projectile>`, `Map<String, SkillSet>` |
| Design pattern | **Strategy** (`SkillSet`) dan **Factory** (`DaoFactory`) |
| Multithreading | `GameLoop` di thread terpisah, ekspor dengan `SwingWorker` |

### 🧪 Pengujian
Uji JUnit ada di folder `test/`. Di NetBeans, klik kanan proyek lalu pilih **Test** (Alt+F6).

## 🤖 5. Atribusi AI

Proyek ini dikerjakan dengan **bantuan AI (Claude)**. Bagian yang dibantu ditandai komentar `ATRIBUSI AI` di kode.

| Area | Bagian yang dibantu |
|---|---|
| Rancangan | Hierarki eksepsi, `Dao<T>`, `DaoFactory`, `GameObject`, `SkillSet`, pemisahan controller |
| Kelas utuh | `MainMenuPanel`, `LoadingPanel`, `GameLoop`, `SurvivalSave`, `AuthController`, `ProfileController`, `ScoreController` |
| Tampilan | Layar login, tema warna, tombol bergambar, menu akhir pertandingan |
| Permainan | EXP dan level, simpan/lanjutkan, target skill di mode Bertahan, penyesuaian ukuran serangan |
| Refactoring | Pemindahan logika dari `Db`, `Fighter`, dan panel ke kelas terpisah |
| Audio | Musik lobi `music_lobby.wav` dibuat lewat skrip sintesis yang ditulis AI |
| Dokumentasi | Draf README dan diagram kelas ini |

---

<div align="center">

**Dibuat dengan ☕ Java di Medan** 🇮🇩

</div>
