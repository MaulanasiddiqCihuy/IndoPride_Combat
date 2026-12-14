package logic;

/**
 * Besar EXP yang didapat dari mode Petualangan.
 *
 * <p>ATRIBUSI AI (Claude): angka dan rumus hadiah EXP dirancang dengan bantuan AI, lalu dipindah dari
 * BattlePanel ke kelas terpisah agar bisa diuji.</p>
 */
public final class ExpRules {
    private ExpRules() {
    }

    /** EXP menang satu pertarungan: kroco 16 + 2n, bos 60 + 6n (n = nomor babak global, mulai 0). */
    public static int fightReward(boolean boss, int chapterNumber) {
        int n = Math.max(0, chapterNumber);
        return boss ? 60 + 6 * n : 16 + 2 * n;
    }

    /** Bonus menamatkan babak: 50 untuk pertama kali, 10 bila mengulang. */
    public static int clearBonus(boolean firstClear) {
        return firstClear ? 50 : 10;
    }
}
