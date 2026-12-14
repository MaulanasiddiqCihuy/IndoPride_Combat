package game;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** Menguji game loop di thread terpisah. ATRIBUSI AI (Claude): dibuat dengan bantuan AI. */
class GameLoopTest {
    @Test
    void berjalanDiThreadLainDanBerhentiBersih() throws Exception {
        AtomicInteger ticks = new AtomicInteger();
        Thread[] seen = new Thread[1];
        GameLoop loop = new GameLoop("uji-loop", 5, () -> {
            ticks.incrementAndGet();
            seen[0] = Thread.currentThread();
        });
        loop.start();
        Thread.sleep(150);
        assertTrue(loop.isRunning());
        assertTrue(ticks.get() > 5, "loop harus sudah beberapa kali berdetak");
        assertTrue(seen[0] != Thread.currentThread(), "tick berjalan di thread terpisah");

        loop.stop();
        int after = ticks.get();
        Thread.sleep(80);
        assertFalse(loop.isRunning());
        assertTrue(ticks.get() - after <= 1, "setelah stop tidak boleh ada tick baru");
        assertFalse(seen[0].isAlive(), "thread loop harus sudah selesai");
    }

    @Test
    void stopTanpaStartAmanDanStartDuaKaliAman() {
        GameLoop loop = new GameLoop("uji", 5, () -> { });
        loop.stop();
        loop.start();
        loop.start();
        loop.stop();
        assertFalse(loop.isRunning());
    }
}
