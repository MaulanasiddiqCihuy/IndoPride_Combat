package model;

import java.util.ArrayList;
import java.util.List;

/**
 * Data mode Petualangan: daftar peta, babak di tiap peta, dan musuhnya.
 * Setiap babak = 4 pertarungan (3 tikus kroco + 1 tikus bos).
 * Ingin menambah peta/babak/hadiah karakter? Cukup ubah isi maps() di bawah.
 */
public class Adventure {

    public static final int FIGHTS_PER_CHAPTER = 4;   // 3 kroco + 1 bos

    /** Satu babak. */
    public static class Chapter {
        public final int map, index;          // nomor peta & nomor babak (mulai dari 0)
        public final String name, story;
        public final String[] minions;        // nama 3 tikus kroco
        public final String bossName;
        public final String rewardId;         // id karakter hadiah (null = tidak ada)
        public final int number;              // urutan global babak (0..), dipakai untuk kesulitan

        Chapter(int map, int index, int number, String name, String story, String[] minions, String bossName,
                String rewardId) {
            this.map = map;
            this.index = index;
            this.number = number;
            this.name = name;
            this.story = story;
            this.minions = minions;
            this.bossName = bossName;
            this.rewardId = rewardId;
        }

        public String id() {
            return map + "-" + index;
        }

        public String label() {
            return (map + 1) + "-" + (index + 1);
        }

        /** Bintang kesulitan 1..5 */
        public int stars() {
            return Math.min(5, 1 + number * 4 / 27);
        }
    }

    /** Satu peta (pulau). Setiap peta = satu "babak cerita" yang berakhir dengan menemukan satu karakter. */
    public static class MapDef {
        public final String name, subtitle;
        public final String image;            // nama file di assets/maps/ (tanpa .png)
        public final int theme;               // tema arena: 0..2
        public final boolean comingSoon;
        public final List<Chapter> chapters = new ArrayList<>();
        /** Posisi tiap titik lokasi di peta: pecahan (0..1) dari lebar/tinggi GAMBAR pulau. */
        public final double[][] nodes;

        MapDef(String name, String subtitle, String image, int theme, double[][] nodes) {
            this(name, subtitle, image, theme, nodes, false);
        }

        MapDef(String name, String subtitle, String image, int theme, double[][] nodes, boolean comingSoon) {
            this.name = name;
            this.subtitle = subtitle;
            this.image = image;
            this.theme = theme;
            this.comingSoon = comingSoon;
            this.nodes = nodes;
        }
    }

    private static List<MapDef> cache;

    private static final String[] MINION = {"TIKUS KAMPUNG", "TIKUS PASAR", "TIKUS JALANAN", "TIKUS GUDANG", "TIKUS PELABUHAN",
            "TIKUS PENJAGA", "TIKUS RONDA", "TIKUS PENCURI", "TIKUS BEGAL", "TIKUS PREMAN", "TIKUS SELOKAN", "TIKUS TERMINAL"};

    /** Menambah satu peta berisi 4 titik lokasi; lokasi terakhir = bos + hadiah karakter. */
    private static void addMap(List<MapDef> l, String name, String sub, String image, int theme, double[][] nodes,
                               String rewardId, String[] places, String[] stories, String boss) {
        int mi = l.size();
        MapDef m = new MapDef(name, sub, image, theme, nodes);
        for (int i = 0; i < 4; i++) {
            int number = mi * 4 + i;
            String[] minions = {MINION[(number * 3) % MINION.length], MINION[(number * 3 + 1) % MINION.length],
                    MINION[(number * 3 + 2) % MINION.length]};
            m.chapters.add(new Chapter(mi, i, number, places[i], stories[i], minions,
                    i == 3 ? boss : "BOS: " + places[i], i == 3 ? rewardId : null));
        }
        l.add(m);
    }

    /** Id latar animasi (assets/bg) untuk satu babak: nama peta + nama lokasi, sama dengan nama file GIF. */
    public static String bgId(Chapter ch) {
        MapDef m = maps().get(ch.map);
        return slug(m.name) + "__" + slug(ch.name);
    }

    static String slug(String s) {
        return s.toLowerCase().replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
    }

    public static List<MapDef> maps() {
        if (cache != null) return cache;
        List<MapDef> l = new ArrayList<>();
        // urutan peta mengikuti urutan nama file di PETA PETUALANGAN.zip
        addMap(l, "JAWA TENGAH", "Menemukan DR T1RT4", "dr_t1rt4", 1,
                new double[][]{{0.15, 0.38}, {0.36, 0.36}, {0.56, 0.33}, {0.75, 0.15}}, "dr_t1rt4",
                new String[]{"PANTAI SELATAN", "SAWAH BARUNDAK", "KAKI GUNUNG", "MENARA MERAH"},
                new String[]{"Tikus-tikus menguasai pantai. Bersihkan dulu pesisirnya.",
                        "Sawah rusak digerogoti tikus. Petani minta tolong.",
                        "Sarang mereka ada di kaki gunung. Terus naik.",
                        "Di menara merah, seorang dokter nyentrik terkurung. Selamatkan DR T1RT4!"},
                "BOS: RAJA TIKUS MENARA");
        addMap(l, "JAWA BARAT", "Menemukan KANG DM", "kang_dm", 2,
                new double[][]{{0.12, 0.34}, {0.38, 0.46}, {0.52, 0.62}, {0.80, 0.30}}, "kang_dm",
                new String[]{"TUGUH PUTIH", "SAWAH LEMBAH", "GEDUNG PUTIH", "KAMPUNG TIMUR"},
                new String[]{"Tikus mencuri bendera di tugu. Rebut kembali.",
                        "Teras sawah dipenuhi tikus. Lewati lembah itu.",
                        "Gedung besar di tengah kota dijadikan markas tikus.",
                        "Kang DM disandera di kampung timur. Hadapi bos terakhirnya!"},
                "BOS: JURAGAN TIKUS");
        addMap(l, "KOTA CIBADAK", "Menemukan MAMANG GUFRON", "mamang_gufron", 1,
                new double[][]{{0.18, 0.30}, {0.42, 0.30}, {0.60, 0.50}, {0.80, 0.40}}, "mamang_gufron",
                new String[]{"SUNGAI HULU", "TEPI TEBING", "PASAR CIBADAK", "RUMAH TUA"},
                new String[]{"Tikus menyumbat sungai di hulu kota.",
                        "Jalan tebing licin dijaga tikus bersenjata.",
                        "Pasar kota kacau balau. Amankan dagangan warga.",
                        "Mamang Gufron menunggu di rumah tua. Kalahkan bosnya dulu!"},
                "BOS: KEPALA TIKUS CIBADAK");
        addMap(l, "KOTA YOGYAKARTA", "Menemukan MEGACHAN", "megachan", 2,
                new double[][]{{0.12, 0.42}, {0.34, 0.50}, {0.56, 0.30}, {0.80, 0.22}}, "megachan",
                new String[]{"PANTAI PARANGTRITIS", "JALAN MALIOBORO", "TUGUH PUTIH", "CANDI AGUNG"},
                new String[]{"Tikus pantai merusak perahu nelayan.",
                        "Jalan terkenal itu sesak oleh tikus pencopet.",
                        "Tugu kebanggaan kota dikepung tikus.",
                        "Di candi agung, Megachan menunggu. Tembus penjaganya!"},
                "BOS: PENJAGA CANDI TIKUS");
        addMap(l, "KOTA SURAKARTA (SOLO)", "Menemukan MULYONO", "mulyono", 0,
                new double[][]{{0.16, 0.50}, {0.42, 0.52}, {0.66, 0.44}, {0.38, 0.14}}, "mulyono",
                new String[]{"KOLAM TAMAN", "PERSAWAHAN KOTA", "PASAR GEDE", "KERATON"},
                new String[]{"Tikus-tikus bermain di kolam taman.",
                        "Sawah di tengah kota diobrak-abrik tikus.",
                        "Pasar paling ramai di Solo kini milik tikus.",
                        "Mulyono ada di dalam keraton. Hadapi bos penjaga gerbang!"},
                "BOS: PATIH TIKUS KERATON");
        addMap(l, "KOTA SURAKARTA", "Menemukan FUF4F4", "fuf4f4", 1,
                new double[][]{{0.20, 0.50}, {0.45, 0.62}, {0.55, 0.34}, {0.77, 0.15}}, "fuf4f4",
                new String[]{"KAMPUNG KOTA", "GANG SEMPIT", "TUGUH TENGAH", "MENARA SUAR"},
                new String[]{"Tikus berkeliaran di kampung kota.",
                        "Gang sempit jadi sarang tikus preman.",
                        "Tugu di tengah kota dikuasai tikus.",
                        "Fuf4f4 tertahan di menara suar. Naik dan kalahkan bosnya!"},
                "BOS: KAPTEN TIKUS MENARA");
        addMap(l, "KOTA JAKARTA", "Menemukan PARORO", "paroro", 2,
                new double[][]{{0.18, 0.34}, {0.36, 0.56}, {0.62, 0.52}, {0.84, 0.26}}, "paroro",
                new String[]{"STADION", "KAMPUNG BETAWI", "TUGUH MONAS", "GEDUNG PENCAKAR"},
                new String[]{"Tikus menyerbu stadion kota.",
                        "Kampung Betawi diporak-porandakan tikus.",
                        "Tugu Monas dikepung dari segala arah.",
                        "Paroro menunggu di gedung pencakar langit. Tamatkan petualangan!"},
                "BOS: RAJA TIKUS IBU KOTA");
        // ATRIBUSI AI (Claude): peta "Pulau Jawa" (musim berikutnya, belum bisa dimainkan) ditambahkan dengan bantuan AI.
        l.add(new MapDef("PULAU JAWA", "Segera hadir di musim berikutnya", "pulau_jawa", 0, new double[0][], true));
        cache = l;
        return l;
    }

    /** Daftar semua babak berurutan (hanya dari peta yang sudah tersedia). */
    public static List<Chapter> allChapters() {
        List<Chapter> l = new ArrayList<>();
        for (MapDef m : maps()) l.addAll(m.chapters);
        return l;
    }

    /** Membuat musuh ke-step (0..2 = kroco, 3 = bos) untuk babak tertentu. */
    public static CharacterData enemy(Chapter ch, int step) {
        int d = Math.min(7, ch.number * 7 / 27);   // kesulitan 0..7 (28 babak)
        if (step < FIGHTS_PER_CHAPTER - 1) {
            int power = 1 + (d + step) / 3;                      // 1..4
            int speed = 3 + d / 3;                               // 3..5
            int defense = 1 + d / 3;                             // 1..3
            double hp = 0.8 + 0.12 * d + 0.1 * step;             // 0.8..1.84
            int ai = d < 3 ? 0 : 1;
            CharacterData m = CharacterData.rat(ch.minions[step], 1, step, power, speed, defense, hp, ai);
            m.ratSkin = ch.map;                                  // tiap peta punya skin tikus sendiri
            return m;
        }
        int power = 3 + (int) Math.round(d * 0.5);               // 3..7
        int speed = 3 + d / 4;
        int defense = 3;
        double hp = 1.7 + 0.2 * d;                               // 1.7..3.1
        int ai = d < 4 ? 1 : 2;
        CharacterData b = CharacterData.rat(ch.bossName, 2, 0, power, speed, defense, hp, ai);
        b.ratSkin = ch.map;
        return b;
    }
}
