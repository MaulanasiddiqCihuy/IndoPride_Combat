package entity;

/**
 * PUSAT PENYETELAN gambar skill: besar-kecil, kiri-kanan, atas-bawah.
 * ATRIBUSI AI (Claude): dibuat dengan bantuan AI.
 */
public final class SkillTuning {
    private SkillTuning() {
    }

    // + = kanan / bawah, - = kiri / atas (piksel layar)

    // ---- Paroro skill 3: mobil MBG
    public static final double CAR_HEIGHT = 1.45;   // tinggi mobil = 1,45 x tinggi tubuh karakter (naik = lebih besar)
    public static final double CAR_DX = 0;          // geser kanan(+) / kiri(-)
    public static final double CAR_DY = -4;         // geser bawah(+) / atas(-)
    
    public static final double FRUIT_HANG = 0.75; // buah saat menggantung (1.0 = ukuran sebelumnya)
    public static final double FRUIT_FALL = 0.55; // buah saat jatuh dan di tanah
    public static final double FRUIT_BOOM = 0.85; // ledakan
    public static final double FRUIT_Y = 0.55; // makin kecil = makin turun (sebelumnya 0.79)

    // ---- Paroro skill 1: pohon sawit
    public static final double TREE_HEIGHT = 3.2;   // tinggi pohon = 3,2 x tinggi tubuh karakter
    public static final double TREE_DX = 0;
    public static final double TREE_DY = 8;

    // ---- Kang DM skill 1: laser dari HP
    public static final double KD_LASER_X = 44;     // jarak ke depan dari tengah badan
    public static final double KD_LASER_Y = 58;     // tinggi dari tanah (makin kecil = makin ke bawah)

    // ---- Dr T1rt4 skill 2: semburan dari mulut
    public static final double TIRTA_BEAM_X = 26;
    public static final double TIRTA_BEAM_Y = 64;   // makin kecil = makin ke bawah
    public static final double TIRTA_BIG_X = 35;    // versi raksasa: posisi mulut di frame g_s2_6
    public static final double TIRTA_BIG_Y = 228;

    // --- Dr T1rt4 FASE 3 ---
    public static final double TIRTA_BASIC_DMG = 2.0;   // basic attack fase 3: 2x damage bentuk biasa
    public static final double TIRTA_ARMOR_DMG = 0.35;  // damage yang tetap masuk saat skill 3 / fase 3
    public static final int TIRTA_STRONG_CC = 60;       // stun minimal (frame) yang tembus kekebalan
    public static final double TIRTA_AIR_H = 200;       // tinggi musuh saat terbang (makin besar makin tinggi)
    public static final double TIRTA_PIN_H = 110;       // tinggi minimal musuh saat nyangkut di dinding
    public static final int TIRTA_AIR_TIME = 100;       // lama musuh melayang (60 = 1 detik)
    public static final double TIRTA_WALL_RANGE = 300;  // jarak ke dinding supaya laser menempelkan musuh
    public static final int TIRTA_WALL_TIME = 90;       // lama musuh nyangkut di dinding
    public static final double TIRTA_DASH_DMG = 14;     // damage tabrakan dash
    public static final int TIRTA_DASH_STUN = 45;

    // --- Megachan ---
    public static final double MEGA_SK2_SCALE = 1.35;   // ukuran karakter saat skill 2
}