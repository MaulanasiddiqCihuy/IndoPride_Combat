package assets;

import util.AppLog;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

/**
 * Atlas sprite Mamang Gufron: src/assets/sprites/mamang_gufron/<nama>.png
 * Tiap baris atlas.txt = "nama anchorX anchorY" (titik pijak kaki di dalam gambar).
 */
public class GufronSprites {
    private static final String BASE = "/assets/sprites/mamang_gufron/";
    private static final Map<String, int[]> anchors = new HashMap<>();
    private static boolean loaded;
    /** Frame disimpan BAKE kali lebih besar dari ukuran layar (kualitas lebih tinggi). */
    private static final double BAKE = 3.0;

    private static void init() {
        if (loaded) return;
        loaded = true;
        try (InputStream in = GufronSprites.class.getResourceAsStream(BASE + "atlas.txt")) {
            if (in == null) return;
            BufferedReader r = new BufferedReader(new InputStreamReader(in));
            String line;
            while ((line = r.readLine()) != null) {
                String[] p = line.trim().split("\\s+");
                if (p.length == 3) anchors.put(p[0], new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2])});
            }
        } catch (Exception e) {
            AppLog.warn("Gagal membaca atlas.txt", e);
        }
    }

    /** Nilai tambahan dari atlas.txt (baris "nama nilai 0"); default bila tidak ada. */
    public static int extra(String name, int def) {
        init();
        int[] a = anchors.get(name);
        return a == null ? def : a[0];
    }

    public static boolean available() {
        init();
        return !anchors.isEmpty() && AssetManager.image(BASE + "idle_0.png") != null;
    }

    public static BufferedImage image(String name) {
        return AssetManager.image(BASE + name + ".png");
    }

    /** Gambar frame dengan titik pijak di (x, y). flip = menghadap kiri. scale 1.0 = ukuran normal di layar. */
    public static void draw(Graphics2D g, String name, double x, double y, boolean flip, double scale, float alpha) {
        init();
        BufferedImage img = image(name);
        int[] a = anchors.get(name);
        if (img == null || a == null) return;
        SpriteCache.draw(g, img, a[0], a[1], x, y, flip, scale / BAKE, 1, 1, 0, alpha);
    }

    public static void draw(Graphics2D g, String name, double x, double y, boolean flip) {
        draw(g, name, x, y, flip, 1.0, 1f);
    }
}
