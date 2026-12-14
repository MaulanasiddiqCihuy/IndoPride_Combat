package model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Menguji daftar peta Petualangan, termasuk peta "next season". ATRIBUSI AI (Claude): dibuat dengan bantuan AI. */
class AdventureTest {
    @Test
    void petaTerakhirAdalahPulauJawaMusimBerikutnya() {
        List<Adventure.MapDef> maps = Adventure.maps();
        Adventure.MapDef last = maps.get(maps.size() - 1);
        assertEquals("PULAU JAWA", last.name);
        assertTrue(last.comingSoon);
        assertTrue(last.chapters.isEmpty(), "peta musim berikutnya belum punya babak");
    }

    @Test
    void petaLainBisaDimainkanDanPunyaBabak() {
        List<Adventure.MapDef> maps = Adventure.maps();
        for (int i = 0; i < maps.size() - 1; i++) {
            assertFalse(maps.get(i).comingSoon, "peta " + maps.get(i).name);
            assertFalse(maps.get(i).chapters.isEmpty());
        }
    }
}
