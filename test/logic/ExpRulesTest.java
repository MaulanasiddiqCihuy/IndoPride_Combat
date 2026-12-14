package logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Menguji hadiah EXP Petualangan. ATRIBUSI AI (Claude): dibuat dengan bantuan AI. */
class ExpRulesTest {
    @Test
    void krocoDanBos() {
        assertEquals(16, ExpRules.fightReward(false, 0));
        assertEquals(60, ExpRules.fightReward(true, 0));
        assertEquals(24, ExpRules.fightReward(false, 4));
        assertEquals(84, ExpRules.fightReward(true, 4));
    }

    @Test
    void bonusPertamaLebihBesarDariUlang() {
        assertTrue(ExpRules.clearBonus(true) > ExpRules.clearBonus(false));
    }
}
