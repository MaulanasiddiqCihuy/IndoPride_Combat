package logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Menguji rumus EXP/level. ATRIBUSI AI (Claude): kasus uji dibuat dengan bantuan AI. */
class LevelSystemTest {

    @Test
    void nilaiBatas_99ExpMasihLevel1_100ExpLevel2() {
        assertEquals(1, LevelSystem.levelFor(99));
        assertEquals(2, LevelSystem.levelFor(100));
    }

    @Test
    void nilaiBatas_totalExp250TepatLevel3DenganSisaNol() {
        // level1 butuh 100, level2 butuh 150 -> 250 = awal level 3
        assertEquals(3, LevelSystem.levelFor(250));
        assertEquals(0, LevelSystem.expInLevel(250));
        assertEquals(149, LevelSystem.expInLevel(249));
    }

    @Test
    void keadaanGagal_expNegatifDiperlakukanNol() {
        assertEquals(1, LevelSystem.levelFor(-50));
        assertEquals(0, LevelSystem.expInLevel(-50));
    }

    @Test
    void kebutuhanExpNaikLima_puluhPerLevel() {
        assertEquals(100, LevelSystem.expToNext(1));
        assertEquals(150, LevelSystem.expToNext(2));
        assertEquals(100, LevelSystem.expToNext(0), "level di bawah 1 dianggap level 1");
    }
}
