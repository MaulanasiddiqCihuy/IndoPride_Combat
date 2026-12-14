package logic;

/**
 * Aturan EXP dan level (murni hitungan, tanpa Swing / berkas) sehingga mudah diuji JUnit.
 * Naik dari level L ke L+1 butuh 100 + 50 * (L - 1) EXP.
 *
 * <p>ATRIBUSI AI (Claude): rumus level dirancang dengan bantuan AI; dipindah dari Progress ke kelas
 * terpisah agar logika permainan terpisah dari kode gambar.</p>
 */
public final class LevelSystem {
    private LevelSystem() {
    }

    /** EXP yang dibutuhkan untuk naik dari {@code level} ke level berikutnya (level minimal 1). */
    public static int expToNext(int level) {
        return 100 + 50 * (Math.max(1, level) - 1);
    }

    /** Level untuk total EXP tertentu. EXP negatif diperlakukan 0. */
    public static int levelFor(int totalExp) {
        int lv = 1, left = Math.max(0, totalExp);
        while (left >= expToNext(lv)) {
            left -= expToNext(lv);
            lv++;
        }
        return lv;
    }

    /** EXP yang sudah terkumpul di dalam level sekarang (0 .. expToNext - 1). */
    public static int expInLevel(int totalExp) {
        int lv = 1, left = Math.max(0, totalExp);
        while (left >= expToNext(lv)) {
            left -= expToNext(lv);
            lv++;
        }
        return left;
    }
}
