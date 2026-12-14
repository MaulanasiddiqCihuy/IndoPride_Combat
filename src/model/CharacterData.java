package model;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Data satu karakter: nama, warna stickman, dan atribut (skala 1-10).
 * Untuk Pixel Art: taruh gambar di src/assets/portraits/<nama-kecil>.png
 * dan src/assets/sprites/<nama-kecil>/idle.png dst (lihat README).
 */
public class CharacterData {
    public final String name;
    public final Color color;
    public final int power, speed, technique, defense;
    public final String skill1Name, skill2Name;

    // ---- khusus musuh Petualangan (tikus). Karakter biasa memakai nilai default. ----
    public int ratKind = 0;          // 0 = karakter biasa, 1 = tikus kroco, 2 = tikus bos (bertongkat)
    public int ratVariant = 0;       // variasi warna tikus kroco (0-2)
    public int ratSkin = -1;         // skin tikus per peta/babak (0-7); -1 = skin bawaan
    public double hpMult = 1.0;      // pengali "nyawa": damage yang diterima dibagi angka ini
    public double reach = 64;        // jangkauan pukulan dasar
    public double bodyH = 90, bodyW = 36;   // ukuran hurtbox
    public double stunMult = 1.0;    // < 1 = lebih tahan terhadap stun
    public int aiLevel = 1;          // tingkat AI musuh (0-2)

    // ---- karakter khusus pixel-art beranimasi (Mamang Gufron): punya skill ke-3 & lompat ganda ----
    public boolean custom = false;
    public String skill3Name = "";

    // ---- karakter sprite-sheet HD (MULYONO, MEGACHAN): lompat ganda, lari, dash; skill menyusul ----
    public boolean hd = false;
    public boolean noSkills = false;
    public String skillSet = "";     // "dr" = DR T1RT4, "kd" = KANG DM (skill HD khusus)

    public boolean isRat() {
        return ratKind > 0;
    }

    public CharacterData(String name, Color color, int power, int speed, int technique, int defense,
                         String skill1Name, String skill2Name) {
        this.name = name;
        this.color = color;
        this.power = power;
        this.speed = speed;
        this.technique = technique;
        this.defense = defense;
        this.skill1Name = skill1Name;
        this.skill2Name = skill2Name;
    }

    /** Membuat musuh tikus untuk mode Petualangan. */
    public static CharacterData rat(String name, int kind, int variant, int power, int speed, int defense,
                                    double hpMult, int aiLevel) {
        CharacterData d = new CharacterData(name, new Color(120, 114, 108), power, speed, kind == 2 ? 3 : 0, defense,
                kind == 2 ? "Stick Rush" : "-", "-");
        d.ratKind = kind;
        d.ratVariant = variant;
        d.hpMult = hpMult;
        d.aiLevel = aiLevel;
        if (kind == 2) {
            d.reach = 90;
            d.bodyH = 106;
            d.bodyW = 44;
            d.stunMult = 0.55;
        } else {
            d.bodyH = 82;
        }
        return d;
    }

    /** Mamang Gufron: sprite animasi di assets/sprites/mamang_gufron/, 3 skill, lompat ganda. */
    public static CharacterData gufron() {
        CharacterData d = new CharacterData("MAMANG GUFRON", new Color(236, 200, 110), 6, 5, 7, 5,
                "Semut Raksasa", "Laser Bidadari");
        d.custom = true;
        d.skill3Name = "Babi Hutan";
        d.reach = 80;
        d.bodyH = 104;
        d.bodyW = 40;
        return d;
    }

    /** MULYONO: sprite HD + 3 skill (Hujan Jalan Tol, Makan Nasi, Podium Rakyat). */
    public static CharacterData mulyono() {
        CharacterData d = new CharacterData("MULYONO", new Color(96, 132, 220), 5, 7, 5, 6, "Hujan Jalan Tol", "Makan Nasi");
        d.hd = true;
        d.skillSet = "mul";
        d.skill3Name = "Podium Rakyat";
        d.reach = 66;
        d.bodyH = 100;
        d.bodyW = 38;
        return d;
    }

    /** MEGACHAN: sprite HD + 3 skill (Banteng Seruduk, Pulau Jatuh, Teriak Rakyat). */
    public static CharacterData megachan() {
        CharacterData d = new CharacterData("MEGACHAN", new Color(226, 62, 54), 6, 4, 6, 7, "Banteng Seruduk", "Pulau Jatuh");
        d.hd = true;
        d.skillSet = "meg";
        d.skill3Name = "Teriak Rakyat";
        d.reach = 64;
        d.bodyH = 96;
        d.bodyW = 38;
        return d;
    }

    /** FUF4F4: sprite-sheet HD + kombo 3 serangan. Skill menyusul. */
    public static CharacterData fuf4f4() {
        CharacterData d = new CharacterData("FUF4F4", new Color(110, 172, 236), 6, 6, 5, 5, "Cairan Asam", "Hakim Palu");
        d.hd = true;
        d.skillSet = "fuf";
        d.skill3Name = "Pengejar Musuh";
        d.reach = 68;
        d.bodyH = 100;
        d.bodyW = 38;
        return d;
    }

    /** DR T1RT4: sprite HD + 3 skill (Hantaman, Cairan, Mode Raksasa 7 detik). */
    public static CharacterData drTirta() {
        CharacterData d = new CharacterData("DR T1RT4", new Color(188, 124, 56), 7, 5, 6, 5, "Hantaman Raksasa", "Semburan Cairan");
        d.hd = true;
        d.skillSet = "dr";
        d.skill3Name = "Mode Raksasa";
        d.reach = 68;
        d.bodyH = 100;
        d.bodyW = 38;
        return d;
    }

    /** KANG DM: sprite HD + 3 skill (Laser HP, Barak Tentara, Hujan Cangcut). */
    public static CharacterData kangDm() {
        CharacterData d = new CharacterData("KANG DM", new Color(236, 236, 244), 6, 5, 7, 5, "Laser HP", "Barak Tentara");
        d.hd = true;
        d.skillSet = "kd";
        d.skill3Name = "Hujan Cangcut";
        d.reach = 66;
        d.bodyH = 100;
        d.bodyW = 38;
        return d;
    }

    /** PARORO: sprite HD. Skill menyusul. */
    public static CharacterData paroro() {
        CharacterData d = new CharacterData("PARORO", new Color(196, 168, 108), 6, 5, 5, 6, "Pohon Sawit", "Teriakan Gelombang");
        d.hd = true;
        d.skillSet = "par";
        d.skill3Name = "Mobil MBG";
        d.reach = 66;
        d.bodyH = 98;
        d.bodyW = 38;
        return d;
    }

    /** Nama file untuk gambar pixel art (huruf kecil, spasi jadi _). */
    public String id() {
        return name.toLowerCase().replace(' ', '_');
    }

    /** Daftar karakter awal. Tambah karakter baru cukup dengan menambah baris di sini. */
    public static List<CharacterData> roster() {
        List<CharacterData> l = new ArrayList<>();
        l.add(gufron());
        l.add(mulyono());
        l.add(megachan());
        l.add(fuf4f4());
        l.add(drTirta());
        l.add(kangDm());
        l.add(paroro());
        return l;
    }
}
