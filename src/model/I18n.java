package model;

import java.util.HashMap;
import java.util.Map;

/** Terjemahan teks antarmuka (Bahasa Indonesia / English). Teks yang tidak ada di kamus ditampilkan apa adanya. */
public final class I18n {
    private I18n() {
    }

    // {Indonesia, English}
    private static final String[][] PAIRS = {
            {"PETUALANGAN", "ADVENTURE"}, {"LAWAN KOMPUTER", "PLAY VS COMPUTER"}, {"LOKAL 1 VS 1", "LOCAL 1 VS 1"},
            {"MODE LATIHAN", "TRAINING MODE"}, {"KARAKTER", "CHARACTER"}, {"PENGATURAN", "SETTINGS"}, {"KELUAR", "EXIT"},
            {"W / S  atau  PANAH : PILIH        ENTER / F / KLIK : MASUK        F9 : MUTE", "W / S  or  ARROWS : SELECT        ENTER / F / CLICK : ENTER        F9 : MUTE"},
            {"< KEMBALI", "< BACK"},
            {"PILIH KARAKTERMU", "CHOOSE YOUR FIGHTER"}, {"PILIH KARAKTER", "SELECT YOUR FIGHTER"}, {"MULAI PERTARUNGAN", "START BATTLE"},
            {"PEMAIN 1", "PLAYER 1"}, {"PEMAIN 2", "PLAYER 2"}, {"KOMPUTER", "COMPUTER"}, {"TERKUNCI", "LOCKED"},
            {"KOMPUTER SEDANG MEMILIH...", "COMPUTER IS CHOOSING..."}, {"MODE LATIHAN ", "TRAINING MODE "},
            {"PILIH KESULITAN KOMPUTER", "CHOOSE COMPUTER DIFFICULTY"},
            {"Semakin tinggi, semakin kuat dan agresif komputernya", "The higher, the stronger and more aggressive the computer"},
            {"MUDAH", "EASY"}, {"SEDANG", "MEDIUM"}, {"SULIT", "HARD"}, {"AHLI", "EXPERT"},
            {"Lawan santai: jarang menyerang & memakai skill, sering lengah.", "Relaxed: rarely attacks or uses skills, often careless."},
            {"Seimbang: menyerang, memblok dan memakai skill secukupnya.", "Balanced: attacks, blocks and uses skills fairly."},
            {"Agresif: jarang diam, sering menghindar, memblok dan memakai skill.", "Aggressive: rarely idle, often dodges, blocks and uses skills."},
            {"Brutal: refleks cepat, hampir tanpa jeda, skill dipakai terus.", "Brutal: fast reflexes, almost no pauses, skills used constantly."},
            {"W / S : PILIH      ENTER / F : LANJUT      ESC : KEMBALI", "W / S : SELECT      ENTER / F : NEXT      ESC : BACK"},
            {"PILIH MAP", "SELECT MAP"}, {"MAP ACAK", "RANDOM MAP"}, {"Pilih map secara acak", "Pick a random map"},
            {"W A S D / PANAH : PILIH     ENTER / F : MULAI     ESC : KEMBALI     ? = ACAK", "W A S D / ARROWS : SELECT     ENTER / F : START     ESC : BACK     ? = RANDOM"},
            {"KARAKTER", "CHARACTER"}, {"TERSEDIA", "AVAILABLE"}, {"TERKUNCI  -  MENANGKAN BABAK PETUALANGAN", "LOCKED  -  WIN AN ADVENTURE CHAPTER"},
            {"KONTROL PLAYER 1", "PLAYER 1 CONTROLS"}, {"HASIL SERANGAN", "ATTACK RESULT"}, {"DAMAGE TERAKHIR : ", "LAST DAMAGE : "}, {"TOTAL DAMAGE : ", "TOTAL DAMAGE : "},
            {"1  DIAM", "1  IDLE"}, {"2  BLOK", "2  BLOCK"}, {"3  MENYERANG", "3  ATTACK"}, {"LATIHAN", "TRAINING"},
            {"F5 : RESET POSISI      ESC : KELUAR", "F5 : RESET POSITION      ESC : EXIT"},
            {"A / D      JALAN", "A / D      MOVE"}, {"W            LOMPAT (2x = GANDA)", "W            JUMP (2x = DOUBLE)"},
            {"F             PUKUL (KLIK 2x)", "F             PUNCH (2x = COMBO)"}, {"X             TENDANG", "X             KICK"},
            {"R             BLOK", "R             BLOCK"}, {"SHIFT     LARI (TAHAN) / DASH (2x)", "SHIFT     RUN (HOLD) / DASH (2x)"},
            {"G  H  T      SKILL 1 2 3", "G  H  T      SKILL 1 2 3"},
            {"A D / PANAH / GESER / RODA MOUSE : GANTI KARAKTER      ESC : KEMBALI", "A D / ARROWS / DRAG / WHEEL : CHANGE CHARACTER      ESC : BACK"},
            // pengaturan
            {"PENGATURAN ", "SETTINGS "}, {"KESULITAN KOMPUTER", "COMPUTER DIFFICULTY"}, {"VOLUME MUSIK", "MUSIC VOLUME"}, {"VOLUME EFEK", "EFFECTS VOLUME"},
            {"VOLUME SUARA SKILL", "SKILL VOICE VOLUME"}, {"BAHASA", "LANGUAGE"}, {"ATUR TOMBOL PEMAIN 1", "CONFIGURE PLAYER 1 KEYS"},
            {"ATUR TOMBOL PEMAIN 2", "CONFIGURE PLAYER 2 KEYS"}, {"Bahasa Indonesia", "English"},
            {"W/S : PILIH    A/D : UBAH    ENTER : BUKA    ESC : KEMBALI    U : BUKA SEMUA    X : RESET PETUALANGAN", "W/S : SELECT    A/D : CHANGE    ENTER : OPEN    ESC : BACK    U : UNLOCK ALL    X : RESET ADVENTURE"},
            {"SEMUA KARAKTER TERBUKA", "ALL FIGHTERS UNLOCKED"}, {"PROGRES PETUALANGAN DIRESET", "ADVENTURE PROGRESS RESET"},
            {"TOMBOL PEMAIN 1", "PLAYER 1 KEYS"}, {"TOMBOL PEMAIN 2", "PLAYER 2 KEYS"},
            {"W/S : PILIH    ENTER : GANTI TOMBOL    R : KEMBALIKAN BAWAAN    ESC : KEMBALI", "W/S : SELECT    ENTER : CHANGE KEY    R : RESTORE DEFAULTS    ESC : BACK"},
            {"TEKAN TOMBOL BARU...  (ESC batal)", "PRESS A NEW KEY...  (ESC cancels)"},
            {"Jalan kiri", "Move left"}, {"Jalan kanan", "Move right"}, {"Lompat", "Jump"}, {"Pukul", "Punch"}, {"Tendang", "Kick"},
            {"Skill 1", "Skill 1"}, {"Skill 2", "Skill 2"}, {"Skill 3", "Skill 3"}, {"Blok", "Block"}, {"Lari / Dash", "Run / Dash"},
            {"BANTUAN MUSUH: ", "ENEMY REINFORCEMENT: "},
            // akun & login
            {"MASUK", "SIGN IN"}, {"NAMA PENGGUNA", "USERNAME"}, {"KATA SANDI", "PASSWORD"},
            {"KELUAR AKUN", "LOGOUT"}, {"MASUK AKUN", "LOGIN"},
            {"ISI USERNAME DAN PASSWORD", "ENTER USERNAME AND PASSWORD"},
            {"USERNAME ATAU PASSWORD SALAH", "WRONG USERNAME OR PASSWORD"},
            {"TAB / PANAH : GANTI KOLOM        ENTER : MASUK        DAFTAR : BUAT AKUN BARU", "TAB / ARROWS : SWITCH FIELD        ENTER : SIGN IN        REGISTER : NEW ACCOUNT"},
            {"DAFTAR", "REGISTER"}, {"PAPAN SKOR", "SCOREBOARD"}, {"PROFIL", "PROFILE"},
            {"W/S : PILIH    A/D : UBAH    ENTER : BUKA    ESC : KEMBALI", "W/S : SELECT    A/D : CHANGE    ENTER : OPEN    ESC : BACK"},
            {"W/S : PILIH    A/D : UBAH    ENTER : BUKA    ESC : KEMBALI    X : RESET PETUALANGAN", "W/S : SELECT    A/D : CHANGE    ENTER : OPEN    ESC : BACK    X : RESET ADVENTURE"},
            {"W / S  atau  PANAH : PILIH        ENTER / F / KLIK : MASUK        L : KELUAR AKUN        F9 : MUTE", "W / S  or  ARROWS : SELECT        ENTER / F / CLICK : ENTER        L : LOGOUT        F9 : MUTE"},
            // menu utama baru
            {"MODE PETUALANGAN", "ADVENTURE MODE"}, {"VS COMPUTER", "VS COMPUTER"}, {"MAIN", "PLAY"}, {"NEXT UPDATE", "NEXT UPDATE"},
            {"SELESAI", "CLEARED"}, {"BABAK ", "CHAPTER "}, {"GUNAKAN", "USE"}, {"DIGUNAKAN", "IN USE"},
            {"PETA TERKUNCI  -  TAMATKAN PETA SEBELUMNYA", "MAP LOCKED  -  FINISH THE PREVIOUS MAP"},
            {"SEGERA HADIR  -  NEXT UPDATE", "COMING SOON  -  NEXT UPDATE"},
            {"A / D : GESER PETA     ENTER : MAIN     M : MODE     C : KARAKTER     L : KELUAR AKUN     F9 : MUTE",
                    "A / D : SLIDE MAP     ENTER : PLAY     M : MODE     C : CHARACTER     L : LOGOUT     F9 : MUTE"},
            {"W / A / S / D : PILIH     ENTER : OK     ESC : KEMBALI", "W / A / S / D : SELECT     ENTER : OK     ESC : BACK"},
            {"TERKUNCI  -  MENANGKAN BABAK PETUALANGAN UNTUK MEMBUKA", "LOCKED  -  WIN AN ADVENTURE CHAPTER TO UNLOCK"},
    };
    private static final Map<String, String[]> MAP = new HashMap<>();

    static {
        for (String[] p : PAIRS) {
            MAP.put(p[0], p);
            MAP.put(p[1], p);
        }
    }

    /** Terjemahkan teks ke bahasa yang dipilih (Settings.lang: 0 = Indonesia, 1 = English). */
    public static String t(String s) {
        if (s == null) return null;
        String[] p = MAP.get(s);
        if (p != null) return p[Settings.lang == 0 ? 0 : 1];
        // teks dengan awalan/akhiran dinamis
        for (String[] q : PAIRS) {
            if (q[0].endsWith(" ") || q[0].endsWith(": ") || q[0].endsWith(" : ")) {
                if (s.startsWith(q[0])) return q[Settings.lang == 0 ? 0 : 1] + s.substring(q[0].length());
                if (s.startsWith(q[1])) return q[Settings.lang == 0 ? 0 : 1] + s.substring(q[1].length());
            }
        }
        return s;
    }
}
