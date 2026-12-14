package assets;

import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import util.AppLog;

/**
 * Latar animasi dari deretan frame JPEG (hasil konversi GIF, 960 x 540) di folder assets.
 * Frame didekode satu per satu (bukan dimuat semua sekaligus) supaya memori kecil; frame berikutnya
 * disiapkan di thread latar sehingga penggambaran tidak tersendat.
 *
 * <p>ATRIBUSI AI (Claude): kelas ini dibuat dengan bantuan AI untuk memutar latar GIF buatan pemilik proyek.</p>
 */
public class FrameAnimation {
    private final String dir;
    private final int[] delays;
    private final int total;
    private final ExecutorService pool = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "frame-prefetch");
        t.setDaemon(true);
        return t;
    });
    private volatile BufferedImage current;
    private volatile BufferedImage next;
    private volatile int currentIdx = -1, nextIdx = -1;
    private long startMs = -1;

    /** @param dir folder classpath, mis. "/assets/ui/bg_lobby" (berisi f000.jpg ... dan frames.txt) */
    public FrameAnimation(String dir) {
        this.dir = dir;
        List<Integer> d = new ArrayList<>();
        try (InputStream in = FrameAnimation.class.getResourceAsStream(dir + "/frames.txt")) {
            if (in != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                String line;
                while ((line = r.readLine()) != null) {
                    line = line.trim();
                    if (!line.isEmpty()) d.add(Math.max(20, Integer.parseInt(line)));
                }
            }
        } catch (IOException | NumberFormatException e) {
            AppLog.warn("Daftar frame animasi tidak terbaca: " + dir, e);
        }
        total = d.size();
        delays = new int[total];
        for (int i = 0; i < total; i++) delays[i] = d.get(i);
    }

    public boolean isAvailable() {
        return total > 0;
    }

    /** Mulai ulang dari frame pertama. */
    public void restart() {
        startMs = System.currentTimeMillis();
    }

    private BufferedImage load(int i) {
        return AssetManager.imageNoCache(dir + String.format("/f%03d.jpg", i));
    }

    /** Frame yang sesuai waktu sekarang (null bila animasi tidak tersedia). Memutar berulang. */
    public BufferedImage frame() {
        if (total == 0) return null;
        if (startMs < 0) restart();
        int cycle = 0;
        for (int dly : delays) cycle += dly;
        long t = (System.currentTimeMillis() - startMs) % cycle;
        int idx = 0;
        while (idx < total - 1 && t >= delays[idx]) {
            t -= delays[idx];
            idx++;
        }
        if (idx != currentIdx) {
            if (idx == nextIdx && next != null) {
                current = next;
            } else {
                current = load(idx);                         // belum sempat disiapkan: muat sekarang
            }
            currentIdx = idx;
            int want = (idx + 1) % total;
            nextIdx = want;
            next = null;
            pool.execute(() -> {
                BufferedImage im = load(want);
                if (nextIdx == want) next = im;
            });
        }
        return current;
    }
}
