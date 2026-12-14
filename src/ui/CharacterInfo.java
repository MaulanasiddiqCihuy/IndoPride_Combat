package ui;

import java.util.HashMap;
import java.util.Map;

/** Teks penjelasan skill tiap karakter untuk halaman CHARACTER. */
final class CharacterInfo {
    private CharacterInfo() {
    }

    /** {nama, penjelasan} untuk skill 1..3. */
    static final Map<String, String[][]> SKILLS = new HashMap<>();

    static {
        SKILLS.put("mamang_gufron", new String[][]{
                {"Semut Raksasa", "Menghentak tongkat ke tanah; cahaya keluar dan rombongan semut raksasa merayap lalu mengeroyok musuh."},
                {"Laser Bidadari", "Tongkat berapi, 4 bidadari pengecoh muncul lalu menembakkan laser lurus ke musuh."},
                {"Babi Hutan", "Mengumpulkan tenaga, asap muncul dan babi hutan keluar dari asap lalu berlari menubruk musuh."}});
        SKILLS.put("mulyono", new String[][]{
                {"Hujan Jalan Tol", "Terbang mengangkat tangan; musuh jadi bayangan hitam, black hole membuka di atasnya dan menjatuhkan 4 potongan jalan tol."},
                {"Makan Nasi", "Makan nasi dengan sendok: darah +40 (boleh lewat 100) dan pengisian skill jadi jauh lebih cepat."},
                {"Podium Rakyat", "Berpidato di podium: SEMUA musuh kaget dan terkena stun (CC keras, tanpa slow). Setelah pidato, penduduk berlari menabrak musuh."}});
        SKILLS.put("megachan", new String[][]{
                {"Banteng Seruduk", "Asap muncul, banteng keluar dan menyeruduk musuh 3 kali sampai terdorong mundur."},
                {"Pulau Jatuh", "Terbang; pulau melayang muncul di atas musuh, membesar lalu jatuh: damage + stun."},
                {"Teriak Rakyat", "Berteriak, teks laser 'HEI POLISI JANGAN INTIMIDASI RAKYATKU' melesat: damage + musuh jadi lambat."}});
        SKILLS.put("fuf4f4", new String[][]{
                {"Cairan Asam", "Berlutut menempel tanah, gelombang cairan asam menyapu ke depan: damage + racun."},
                {"Hakim Palu", "Lingkaran sihir memunculkan Hakim yang memukulkan palu raksasa ke musuh: damage + stun."},
                {"Pengejar Musuh", "Menunjuk musuh; 5 pengejar muncul di kiri dan 5 di kanan lalu berlari menabrak musuh."}});
        SKILLS.put("dr_t1rt4", new String[][]{
                {"Hantaman Raksasa", "Dua tangan raksasa menghantam; tanah retak menjalar dan musuh yang terkena retakan kena STUN."},
                {"Semburan Cairan", "Menyemburkan cairan hijau dari mulut yang menggerogoti musuh."},
                {"Mode Raksasa", "Push-up lalu tubuh jadi 3x lipat selama 7 detik; skill 1 & 2 jadi jauh lebih besar dan sakit."}});
        SKILLS.put("kang_dm", new String[][]{
                {"Laser HP", "Mengeluarkan HP lalu menembakkan laser biru yang menahan musuh."},
                {"Barak Tentara", "Menunjuk musuh; tenda barak tentara jatuh menimpa (stun) lalu meledak."},
                {"Hujan Cangcut", "Awan muncul di atas musuh dan menjatuhkan cangcut sampai menumpuk."}});
        SKILLS.put("paroro", new String[][]{
                {"Pohon Sawit", "Memanggil pohon sawit; buahnya jatuh saat musuh mendekat dan meledak bila mengenai musuh."},
                {"Teriakan Gelombang", "Berteriak mengeluarkan gelombang suara yang membuat musuh terpental dan terkena damage."},
                {"Mobil MBG", "Menunjuk musuh; tanda seru merah muncul, lalu mobil MBG menabrak musuh dengan damage sakit."}});
    }

    static final Map<String, String[]> EN = new HashMap<>();

    static {
        EN.put("mamang_gufron", new String[]{"Hits the ground with his staff; light appears and a swarm of giant ants crawls out to attack the enemy.",
                "Fiery staff; 4 decoy angels appear and fire straight light lasers at the enemy.",
                "A circle of light appears, a wild boar comes out, gets ridden and charges the enemy."});
        EN.put("mulyono", new String[]{"Flies up with raised hands; a black hole opens above the enemy and drops 4 toll road slabs.",
                "Eats rice with a spoon: HP +40 (can exceed 100) and energy refills much faster.",
                "Gives a speech on a podium; every enemy is shocked and locked in a hard stun (no slow), drained slightly, then villagers run and crash into the enemy."});
        EN.put("megachan", new String[]{"Smoke appears, a bull comes out and charges the enemy 3 times, pushing them back each time.",
                "Flies up; a floating island appears above the enemy, grows and falls: damage + stun.",
                "Shouts; a text laser 'HEI POLISI JANGAN INTIMIDASI RAKYATKU' flies out: damage + slows the enemy."});
        EN.put("fuf4f4", new String[]{"Kneels to the ground; a wave of acid sweeps forward: damage + poison.",
                "A magic circle summons the Judge who slams a giant gavel on the enemy: damage + stun.",
                "Points at the enemy; 5 chasers appear on the left and 5 on the right and rush the enemy."});
        EN.put("dr_t1rt4", new String[]{"Two giant hands slam down; the ground cracks and enemies touching the crack get STUNNED.",
                "Spits green liquid from the mouth that eats away at the enemy.",
                "Push-ups, then the body grows 3x for 7 seconds; skills 1 & 2 become far bigger and stronger."});
        EN.put("kang_dm", new String[]{"Takes out a phone and fires a blue laser that pins the enemy.",
                "Points at the enemy; an army barracks tent falls on them (stun) and explodes.",
                "A cloud appears above the enemy and rains underwear until it piles up."});
        EN.put("paroro", new String[]{"Summons an oil palm tree; its fruit drops when the enemy comes near and explodes on contact.",
                "Screams, releasing a sound wave that knocks the enemy back and deals damage.",
                "Points at the enemy; a red '!' marks the spot, then the MBG van crashes into them for heavy damage."});
    }

    static String[][] of(String id) {
        String[][] base = SKILLS.get(id);
        if (base == null || model.Settings.lang == 0) return base;
        String[] en = EN.get(id);
        if (en == null) return base;
        String[][] r = new String[base.length][];
        for (int i = 0; i < base.length; i++) r[i] = new String[]{base[i][0], i < en.length ? en[i] : base[i][1]};
        return r;
    }
}
