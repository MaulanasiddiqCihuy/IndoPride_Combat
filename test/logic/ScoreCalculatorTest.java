package logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Menguji rumus skor mode Bertahan. ATRIBUSI AI (Claude): dibuat dengan bantuan AI. */
class ScoreCalculatorTest {
    @Test
    void babakPertamaTidakMenambahBonus() {
        assertEquals(150, ScoreCalculator.survivalScore(100, 1, 50));
    }

    @Test
    void tiapBabakMenambahSeratus() {
        assertEquals(350, ScoreCalculator.survivalScore(100, 3, 50));
    }

    @Test
    void nilaiBatas_babakNolDiperlakukanBabakSatu() {
        assertEquals(ScoreCalculator.survivalScore(10, 1, 5), ScoreCalculator.survivalScore(10, 0, 5));
    }

    @Test
    void nilaiBatas_formatWaktuDiMenit() {
        assertEquals("00:59", ScoreCalculator.formatTime(59));
        assertEquals("01:00", ScoreCalculator.formatTime(60));
        assertEquals("00:00", ScoreCalculator.formatTime(-3));
    }
}
