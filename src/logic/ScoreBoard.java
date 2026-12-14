package logic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import model.Score;

/**
 * Pengolahan daftar skor: satu pemain hanya tampil sekali dengan skor terbaiknya.
 *
 * <p>ATRIBUSI AI (Claude): method bestPerPlayer ditulis dengan bantuan AI (sebelumnya ada di
 * ScoreboardPanel) agar nama pemain tidak muncul berulang di papan skor.</p>
 */
public final class ScoreBoard {
    private ScoreBoard() {
    }

    /**
     * Mengambil skor terbaik tiap pemain. Daftar masukan harus sudah terurut dari skor tertinggi.
     * Nama dibandingkan tanpa membedakan huruf besar/kecil.
     *
     * @param all   daftar skor terurut menurun (boleh null)
     * @param limit jumlah maksimum baris
     * @return daftar hasil, atau null bila {@code all} null
     */
    public static List<Score> bestPerPlayer(List<Score> all, int limit) {
        if (all == null) return null;
        List<Score> out = new ArrayList<>();
        if (limit <= 0) return out;
        Set<String> seen = new HashSet<>();
        for (Score s : all) {
            String key = s.player == null ? "" : s.player.trim().toLowerCase();
            if (!seen.add(key)) continue;
            out.add(s);
            if (out.size() >= limit) break;
        }
        return out;
    }
}
