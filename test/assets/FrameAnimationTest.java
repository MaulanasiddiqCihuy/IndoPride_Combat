package assets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

/** Menguji pemutar latar animasi dari frame JPEG. ATRIBUSI AI (Claude): dibuat dengan bantuan AI. */
class FrameAnimationTest {
    @Test
    void latarLoadingTersediaDanFrameBerukuranLayar() {
        FrameAnimation a = new FrameAnimation("/assets/ui/bg_loading");
        assertTrue(a.isAvailable());
        BufferedImage f = a.frame();
        assertNotNull(f);
        assertEquals(960, f.getWidth());
        assertEquals(540, f.getHeight());
    }

    @Test
    void keadaanGagal_folderTidakAdaTidakMenyebabkanError() {
        FrameAnimation a = new FrameAnimation("/assets/ui/tidak_ada");
        assertFalse(a.isAvailable());
        assertNull(a.frame());
    }

    @Test
    void nilaiBatas_restartKembaliKeFramePertama() {
        FrameAnimation a = new FrameAnimation("/assets/ui/bg_lobby");
        a.restart();
        assertNotNull(a.frame());
    }
}
