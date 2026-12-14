package logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import model.Score;
import org.junit.jupiter.api.Test;

/** Menguji penyaringan "satu pemain sekali". ATRIBUSI AI (Claude): dibuat dengan bantuan AI. */
class ScoreBoardTest {
    private static Score s(String player, int score) {
        Score x = new Score();
        x.player = player;
        x.score = score;
        return x;
    }

    @Test
    void pemainSamaHanyaTampilSekaliDenganSkorTerbaik() {
        List<Score> in = new ArrayList<>(List.of(s("Developer", 1806), s("Developer", 1193), s("cecep", 800), s("DEVELOPER", 10)));
        List<Score> out = ScoreBoard.bestPerPlayer(in, 10);
        assertEquals(2, out.size());
        assertEquals(1806, out.get(0).score);
        assertEquals("cecep", out.get(1).player);
    }

    @Test
    void nilaiBatas_limitDipatuhi() {
        List<Score> in = List.of(s("a", 3), s("b", 2), s("c", 1));
        assertEquals(2, ScoreBoard.bestPerPlayer(in, 2).size());
        assertEquals(0, ScoreBoard.bestPerPlayer(in, 0).size());
    }

    @Test
    void daftarNullMengembalikanNull() {
        assertNull(ScoreBoard.bestPerPlayer(null, 5));
    }
}
