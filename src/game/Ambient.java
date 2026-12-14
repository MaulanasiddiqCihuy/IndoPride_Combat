package game;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import assets.AssetManager;

/**
 * Latar bergerak yang ringan (tanpa alokasi per frame, posisi dihitung dari tick):
 *   tema 0 = daun beterbangan + awan, tema 1 = debu & bara hangat, tema 2 = kabut laut + burung camar.
 */
public final class Ambient {
    private Ambient() {
    }

    private static final int N = 34;
    private static final double[] SEED = new double[N * 6];

    /** Kecepatan gerak daun (jatuh, angin, goyang, putar). 1.0 = normal; naikkan untuk lebih cepat. */
    private static final double LEAF_SPEED = 1.6;

    static {
        java.util.Random r = new java.util.Random(11);
        for (int i = 0; i < SEED.length; i++) SEED[i] = r.nextDouble();
    }

    private static double s(int i, int k) {
        return SEED[i * 6 + k];
    }

    private static final Color[] LEAF = {
            new Color(92, 176, 72), new Color(132, 196, 70), new Color(224, 168, 60),
            new Color(214, 120, 52), new Color(70, 150, 90)};

    /** Lapisan belakang (di belakang petarung). */
    public static void back(Graphics2D g, long tick, int theme, int W, int H) {
        if (theme == 0) {
            clouds(g, tick, W);
            leaves(g, tick, W, H, 0, N * 2 / 3);
        } else if (theme == 1) {
            motes(g, tick, W, H, 0, N, 0.6f);
        } else {
            mist(g, tick, W, H);
            gulls(g, tick, W);
        }
    }

    /** Lapisan depan (sedikit, melintas di depan petarung supaya terasa berlapis). */
    public static void front(Graphics2D g, long tick, int theme, int W, int H) {
        if (theme == 0) leaves(g, tick, W, H, N * 2 / 3, N);
        else if (theme == 1) motes(g, tick, W, H, N - 6, N, 1f);
    }

    // ATRIBUSI AI (Claude): awan dan daun memakai gambar buatan pemilik proyek (assets/ui/clouds, leaf.png);
    //   gambar procedural lama tetap dipakai sebagai cadangan bila berkas gambar tidak ada.
    private static BufferedImage cloudImg(int i) {
        return AssetManager.image("/assets/ui/clouds/awan_" + (i % 9 + 1) + ".png");
    }

    private static void clouds(Graphics2D g, long tick, int W) {
        if (cloudImg(0) != null) {
            java.awt.Composite oc = g.getComposite();
            for (int i = 0; i < 6; i++) {
                BufferedImage im = cloudImg(i * 2 + 1);
                if (im == null) continue;
                double sp = 0.10 + (i % 4) * 0.05;
                double sc = 0.55 + (i % 3) * 0.18;
                int w = (int) (im.getWidth() * sc), h = (int) (im.getHeight() * sc);
                double cx = ((i * 210 + tick * sp) % (W + w + 80)) - w;
                double cy = 24 + (i % 3) * 46 + (i % 2) * 18;
                g.setComposite(java.awt.AlphaComposite.SrcOver.derive(0.55f + (i % 3) * 0.15f));
                g.drawImage(im, (int) cx, (int) cy, w, h, null);
            }
            g.setComposite(oc);
            return;
        }
        for (int i = 0; i < 5; i++) {
            double sp = 0.12 + i * 0.05;
            double cx = ((i * 260 + tick * sp) % (W + 300)) - 150;
            double cy = 40 + (i % 3) * 38;
            int a = 120 + i * 18;
            g.setColor(new Color(255, 255, 255, a));
            g.fill(new Ellipse2D.Double(cx, cy, 110, 28));
            g.fill(new Ellipse2D.Double(cx + 24, cy - 16, 70, 34));
            g.fill(new Ellipse2D.Double(cx + 58, cy - 6, 62, 24));
        }
    }

    // ATRIBUSI AI (Claude): cache sprite daun yang sudah diperkecil (sekali saja, bertahap) agar tepinya halus
    //   dan tidak ada alokasi per frame.
    private static BufferedImage leafSrcCached;
    private static final BufferedImage[] LEAF_SCALED = new BufferedImage[N];

    private static BufferedImage leafScaled(int i, BufferedImage src) {
        if (src != leafSrcCached) {                         // gambar sumber berubah/dimuat ulang: kosongkan cache
            leafSrcCached = src;
            java.util.Arrays.fill(LEAF_SCALED, null);
        }
        BufferedImage c = LEAF_SCALED[i];
        if (c != null) return c;
        int lw = Math.max(1, (int) (14 + s(i, 0) * 14));
        int lh = Math.max(1, (int) (lw * src.getHeight() / (double) src.getWidth()));
        BufferedImage cur = src;
        // perkecil bertahap (maksimal separuh tiap langkah) supaya hasil tidak bergerigi
        while (cur.getWidth() / 2 >= lw && cur.getHeight() / 2 >= lh) {
            cur = resize(cur, cur.getWidth() / 2, cur.getHeight() / 2);
        }
        cur = resize(cur, lw, lh);
        LEAF_SCALED[i] = cur;
        return cur;
    }

    private static BufferedImage resize(BufferedImage in, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D og = out.createGraphics();
        og.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        og.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        og.drawImage(in, 0, 0, w, h, null);
        og.dispose();
        return out;
    }

    private static void leaves(Graphics2D g, long tick, int W, int H, int from, int to) {
        AffineTransform old = g.getTransform();
        Object oldHint = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        BufferedImage leaf = AssetManager.image("/assets/ui/leaf.png");
        for (int i = from; i < to; i++) {
            double fall = 0.45 + s(i, 0) * 0.9, wind = 0.5 + s(i, 1) * 1.3;
            double t = (tick + s(i, 2) * 4000) * LEAF_SPEED;
            double x = ((s(i, 3) * W + t * wind) % (W + 60)) - 30;
            double y = ((s(i, 4) * H + t * fall) % (H + 40)) - 20;
            double sway = Math.sin(t * 0.05 + s(i, 5) * 6.28) * 14;
            double size = 4 + s(i, 0) * 4;
            g.translate(x + sway, y);
            g.rotate(t * 0.04 * (s(i, 2) - 0.5) * 4 + s(i, 3) * 6.28);
            if (leaf != null) {
                BufferedImage im = leafScaled(i, leaf);
                g.drawImage(im, -im.getWidth() / 2, -im.getHeight() / 2, null);
            } else {
                g.setColor(LEAF[(int) (s(i, 1) * LEAF.length) % LEAF.length]);
                g.fill(new Ellipse2D.Double(-size, -size * 0.45, size * 2, size * 0.9));
            }
            g.setTransform(old);
        }
        if (oldHint != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldHint);
    }

    private static void motes(Graphics2D g, long tick, int W, int H, int from, int to, float k) {
        for (int i = from; i < to; i++) {
            double t = tick + s(i, 2) * 3000;
            double x = (s(i, 3) * W + Math.sin(t * 0.01 + i) * 30 + t * 0.2) % W;
            double y = H - ((s(i, 4) * H + t * (0.25 + s(i, 0) * 0.5)) % H);
            int a = (int) ((60 + 90 * Math.abs(Math.sin(t * 0.03 + i))) * k);
            double r = 1.5 + s(i, 1) * 2.2;
            g.setColor(i % 3 == 0 ? new Color(255, 170, 70, a) : new Color(255, 235, 200, a / 2));
            g.fill(new Ellipse2D.Double(x, y, r * 2, r * 2));
        }
    }

    private static void mist(Graphics2D g, long tick, int W, int H) {
        for (int i = 0; i < 6; i++) {
            double x = ((i * 220 + tick * (0.2 + i * 0.04)) % (W + 400)) - 250;
            double y = 250 + (i % 3) * 36;
            g.setColor(new Color(235, 245, 255, 34));
            g.fill(new Ellipse2D.Double(x, y, 360, 46));
        }
    }

    private static void gulls(Graphics2D g, long tick, int W) {
        g.setColor(new Color(40, 50, 70, 170));
        for (int i = 0; i < 4; i++) {
            double x = ((i * 330 + tick * (0.7 + i * 0.12)) % (W + 120)) - 60;
            double y = 70 + i * 26 + Math.sin(tick * 0.04 + i) * 8;
            double flap = Math.sin(tick * 0.18 + i * 2) * 5;
            Path2D.Double p = new Path2D.Double();
            p.moveTo(x - 10, y + flap);
            p.quadTo(x - 4, y - 5, x, y);
            p.quadTo(x + 4, y - 5, x + 10, y + flap);
            g.setStroke(new java.awt.BasicStroke(2f));
            g.draw(p);
        }
        g.setStroke(new java.awt.BasicStroke(1f));
    }
}