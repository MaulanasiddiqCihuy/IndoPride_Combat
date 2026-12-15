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
 * Atlas sprite HD per karakter: src/assets/sprites/<id>/<anim>_<n>.png
 * atlas.txt : baris pertama "@draw <skala gambar>", lalu "nama anchorX anchorY" (titik pijak kaki).
 * Gambar disiapkan 1.5x lebih besar dari ukuran layar lalu diperkecil dengan interpolasi bicubic
 * supaya tetap tajam (HD) dan tepinya halus tanpa pinggiran hijau.
 */
public class HdSprites {
    public static class Atlas {
        final Map<String, int[]> anchors = new HashMap<>();
        double draw = 0.6667;
        final String base;

        Atlas(String id) {
            base = "/assets/sprites/" + id + "/";
            try (InputStream in = HdSprites.class.getResourceAsStream(base + "atlas.txt")) {
                if (in == null) return;
                BufferedReader r = new BufferedReader(new InputStreamReader(in));
                String line;
                while ((line = r.readLine()) != null) {
                    line = line.trim();
                    if (line.startsWith("@draw")) {
                        draw = Double.parseDouble(line.split("\\s+")[1]);
                    } else {
                        String[] p = line.split("\\s+");
                        if (p.length == 3) anchors.put(p[0], new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2])});
                    }
                }
            } catch (Exception e) {
                AppLog.warn("Gagal membaca atlas sprite HD", e);
            }
        }

        public boolean has(String name) {
            return anchors.containsKey(name);
        }

        /** Jumlah frame dari animasi "<anim>_0..n". */
        public int count(String anim) {
            int n = 0;
            while (anchors.containsKey(anim + "_" + n)) n++;
            return n;
        }

        public boolean ok() {
            return !anchors.isEmpty();
        }
    }

    private static final Map<String, Atlas> atlases = new HashMap<>();

    public static Atlas get(String id) {
        return atlases.computeIfAbsent(id, Atlas::new);
    }

    /** Lebar gambar (dalam piksel layar, tanpa peregangan) - untuk efek yang diregangkan. */
    public static double width(String id, String name) {
        Atlas a = get(id);
        BufferedImage img = AssetManager.image(a.base + name + ".png");
        return img == null ? 0 : img.getWidth() * a.draw;
    }
    
        private static final Map<BufferedImage, int[]> VISIBLE = new java.util.IdentityHashMap<>();

    /** {baris atas, baris bawah} piksel yang tidak transparan pada gambar (di-cache). */
    private static synchronized int[] visibleBounds(BufferedImage img) {
        return VISIBLE.computeIfAbsent(img, im -> {
            int top = -1, bottom = -1;
            for (int y = 0; y < im.getHeight(); y++) {
                boolean any = false;
                for (int x = 0; x < im.getWidth() && !any; x++) any = (im.getRGB(x, y) >>> 24) > 24;
                if (any) {
                    if (top < 0) top = y;
                    bottom = y;
                }
            }
            return top < 0 ? new int[]{0, im.getHeight() - 1} : new int[]{top, bottom};
        });
    }

    /** Tinggi bagian gambar yang terlihat (satuan layar) pada ukuran bawaan atlas. */
    public static double visibleHeight(String id, String name) {
        Atlas a = get(id);
        BufferedImage img = AssetManager.image(a.base + name + ".png");
        if (img == null) return 0;
        int[] b = visibleBounds(img);
        return (b[1] - b[0] + 1) * a.draw;
    }

    /** Pengali ukuran supaya bagian terlihat gambar refName setinggi targetH (pakai pengali sama untuk semua frame). */
    public static double fitFactor(String id, String refName, double targetH) {
        double h = visibleHeight(id, refName);
        return h <= 0 ? 1 : targetH / h;
    }

    /** Lebar bagian gambar yang terlihat setelah dikalikan k. */
    public static double visibleWidth(String id, String name, double k) {
        Atlas a = get(id);
        BufferedImage img = AssetManager.image(a.base + name + ".png");
        if (img == null) return 0;
        return img.getWidth() * a.draw * k;
    }

    /** Menggambar dengan pengali k; tepi BAWAH yang terlihat tepat di (x, groundY). Untuk benda yang berdiri di tanah. */
    public static void drawGrounded(Graphics2D g, String id, String name, double x, double groundY, boolean flip,
                                    double k, double rot, float alpha) {
        Atlas a = get(id);
        BufferedImage img = AssetManager.image(a.base + name + ".png");
        int[] an = a.anchors.get(name);
        if (img == null || an == null) return;
        int[] vb = visibleBounds(img);
        double shift = (vb[1] - an[1]) * a.draw * k;
        SpriteCache.draw(g, img, an[0], an[1], x, groundY - shift, flip, a.draw, k, k, rot, alpha);
    }

    public static boolean available(String id) {
        Atlas a = get(id);
        return a.ok() && AssetManager.image(a.base + "idle_0.png") != null;
    }

    /**
     * Menggambar satu frame dengan titik pijak di (x, y).
     * sx, sy = peregangan tambahan (napas / efek), rot = rotasi (radian) di sekitar titik pijak.
     */
    public static void draw(Graphics2D g, String id, String name, double x, double y, boolean flip,
                            double sx, double sy, double rot, float alpha) {
        Atlas a = get(id);
                BufferedImage img = AssetManager.image(a.base + name + ".png");
        if (img == null) img = AssetManager.image(a.base + name + "w.png");   // cadangan: s1_6 -> s1_6w
        int[] an = a.anchors.get(name);
        if (img == null || an == null) return;
        // ATRIBUSI AI (Claude): frame yang ukurannya jauh lebih besar dari titik pijak di atlas (mis. s1_* Mulyono
        // 850x1200 px padahal atlas dibuat untuk ~140x200 px) diperkecil otomatis dan dipijakkan di tengah-bawah.
        if (img.getHeight() > an[1] * 2) {
            double r = an[1] / (double) img.getHeight();
            SpriteCache.draw(g, img, img.getWidth() / 2.0, img.getHeight(), x, y, flip, a.draw, sx * r, sy * r, rot, alpha);
            return;
        }
        SpriteCache.draw(g, img, an[0], an[1], x, y, flip, a.draw, sx, sy, rot, alpha);
    }
}
