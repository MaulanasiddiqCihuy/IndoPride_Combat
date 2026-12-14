package assets;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * Menggambar sprite dengan kualitas tinggi di ukuran layar SEBENARNYA.
 * Gambar sumber (besar) diperkecil / diperbesar satu kali ke ukuran piksel akhir
 * (bertahap + bicubic, alpha ter-premultiply sehingga tepi tidak berpinggiran),
 * lalu di-cache. Hasilnya tetap tajam saat jendela diperbesar atau di layar pilih karakter.
 */
public class SpriteCache {
    private static final Map<BufferedImage, Map<Integer, BufferedImage>> cache = new HashMap<>();
    private static final Map<BufferedImage, BufferedImage> pre = new HashMap<>();
    private static int entries;

    private static BufferedImage premul(BufferedImage src) {
        BufferedImage p = pre.get(src);
        if (p != null) return p;
        p = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = p.createGraphics();
        g.setComposite(AlphaComposite.Src);
        g.drawImage(src, 0, 0, null);
        g.dispose();
        pre.put(src, p);
        return p;
    }

    private static BufferedImage resize(BufferedImage src, int w, int h, boolean smooth) {
        BufferedImage cur = src;
        // perkecil bertahap (max 2x per langkah) supaya tidak aliasing
        while (cur.getWidth() / 2 >= w && cur.getHeight() / 2 >= h) {
            cur = step(cur, cur.getWidth() / 2, cur.getHeight() / 2, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        }
        return step(cur, w, h, smooth ? RenderingHints.VALUE_INTERPOLATION_BICUBIC
                : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    }

    private static BufferedImage step(BufferedImage src, int w, int h, Object hint) {
        BufferedImage dst = new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = dst.createGraphics();
        g.setComposite(AlphaComposite.Src);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, hint);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, dst.getWidth(), dst.getHeight(), null);
        g.dispose();
        return dst;
    }

    private static BufferedImage scaled(BufferedImage src, double total) {
        int key = (int) Math.round(total * 40);              // kuantisasi 2.5%
        Map<Integer, BufferedImage> m = cache.computeIfAbsent(src, k -> new HashMap<>());
        BufferedImage s = m.get(key);
        if (s == null) {
            if (entries > 2500) {                              // jaga memori saat jendela diubah-ubah
                cache.clear();
                entries = 0;
                m = cache.computeIfAbsent(src, k -> new HashMap<>());
            }
            double t = key / 40.0;
            s = resize(premul(src), Math.max(1, (int) Math.round(src.getWidth() * t)),
                    Math.max(1, (int) Math.round(src.getHeight() * t)), true);
            m.put(key, s);
            entries++;
        }
        return s;
    }

    /**
     * Gambar img dengan titik pijak (ax, ay) [piksel gambar] di (x, y) [koordinat logis].
     * scale = skala logis (tanpa skala jendela). sx, sy = peregangan tambahan, rot = rotasi (radian).
     */
    public static void draw(Graphics2D g, BufferedImage img, double ax, double ay, double x, double y, boolean flip,
                            double scale, double sx, double sy, double rot, float alpha) {
        if (img == null || alpha <= 0) return;
        AffineTransform old = g.getTransform();
        double sg = Math.hypot(old.getScaleX(), old.getShearY());     // skala jendela
        if (sg <= 0) sg = 1;
        double total = scale * sg * Math.max(sx, sy);
        BufferedImage s = scaled(img, total);
        double t = s.getWidth() / (double) img.getWidth();            // skala akhir yang terpakai
        java.awt.Composite oc = g.getComposite();
        Object oi = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, alpha)));
        g.translate(x, y);
        if (rot != 0) g.rotate(rot);
        double fix = scale * Math.max(sx, sy) / t;                    // sisa penyesuaian (hampir 1 / sg)
        g.scale((flip ? -1 : 1) * fix * (sx / Math.max(sx, sy)), fix * (sy / Math.max(sx, sy)));
        g.drawImage(s, (int) Math.round(-ax * t), (int) Math.round(-ay * t), null);
        g.setTransform(old);
        g.setComposite(oc);
        if (oi != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oi);
    }
}
