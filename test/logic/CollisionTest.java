package logic;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.geom.Rectangle2D;
import org.junit.jupiter.api.Test;

/** Menguji tabrakan kotak. ATRIBUSI AI (Claude): dibuat dengan bantuan AI. */
class CollisionTest {
    @Test
    void nilaiBatas_sisiHanyaBersentuhanBukanTabrakan() {
        Rectangle2D a = new Rectangle2D.Double(0, 0, 10, 10);
        Rectangle2D b = new Rectangle2D.Double(10, 0, 10, 10);
        assertFalse(Collision.overlaps(a, b));
    }

    @Test
    void tumpangTindihSatuPikselTabrakan() {
        Rectangle2D a = new Rectangle2D.Double(0, 0, 10, 10);
        Rectangle2D b = new Rectangle2D.Double(9, 0, 10, 10);
        assertTrue(Collision.overlaps(a, b));
    }

    @Test
    void kotakBerpusatDiTitikYangBenar() {
        Rectangle2D.Double box = Collision.centeredBox(100, 50, 28, 28);
        assertTrue(box.contains(100, 50));
        assertTrue(box.getMinX() == 86 && box.getMaxY() == 64);
    }
}
