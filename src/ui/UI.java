package ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import assets.AssetManager;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import util.AppLog;

/** Fungsi bantu menggambar teks, tombol gambar, dan latar. */
public class UI {
    // ATRIBUSI AI (Claude): font Kenia, tombol bergambar (imageButton), dan latar panel baru dibuat dengan bantuan AI
    //   berdasarkan aset desain pemilik proyek (tombol, font Kenia, warna #1f898b).

    /** Ukuran font mulai dari sini memakai font tampilan Kenia (judul, tombol); di bawahnya font tebal yang mudah dibaca. */
    private static final int KENIA_MIN = 24;
    private static Font keniaBase;
    private static boolean keniaTried;
    private static final Map<Integer, Font> FONT_CACHE = new HashMap<>();

    /** Font Kenia (berkas ada di assets/ui/fonts), atau null bila gagal dimuat. */
    private static synchronized Font keniaBase() {
        if (!keniaTried) {
            keniaTried = true;
            try (InputStream in = UI.class.getResourceAsStream("/assets/ui/fonts/Kenia-Regular.ttf")) {
                if (in != null) keniaBase = Font.createFont(Font.TRUETYPE_FONT, in);
            } catch (java.awt.FontFormatException | java.io.IOException e) {
                AppLog.warn("Font Kenia gagal dimuat, memakai font cadangan", e);
            }
        }
        return keniaBase;
    }

    /** Font tampilan Kenia pada ukuran tertentu (cadangan: font tebal biasa). */
    public static Font kenia(int size) {
        Font b = keniaBase();
        return b == null ? new Font("Arial Black", Font.BOLD, size) : b.deriveFont(Font.PLAIN, (float) size);
    }

    /** True bila teks memuat angka atau garis miring (di Kenia angka "1" mirip huruf "I", jadi dipakai font biasa). */
    public static boolean hasDigits(String t) {
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if ((c >= '0' && c <= '9') || c == '/') return true;
        }
        return false;
    }

    public static Font font(int size) {
        return FONT_CACHE.computeIfAbsent(size, sz -> sz >= KENIA_MIN ? kenia(sz) : new Font("Arial Black", Font.BOLD, sz));
    }

    public static void centerText(Graphics2D g, String t, int cx, int y) {
        t = model.I18n.t(t);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(t, cx - fm.stringWidth(t) / 2, y);
    }

    /** Ukuran font terbesar (<= size) agar teks muat dalam maxW. */
    public static int fitSize(Graphics2D g, String t, int size, int maxW) {
        t = model.I18n.t(t);
        int s = size;
        while (s > 7 && g.getFontMetrics(font(s)).stringWidth(t) > maxW) s--;
        return s;
    }

    /** Teks rata kiri yang otomatis mengecil bila terlalu lebar. */
    public static void fitLeft(Graphics2D g, String t, int x, int y, int maxW, int size) {
        Font old = g.getFont();
        g.setFont(font(fitSize(g, t, size, maxW)));
        g.drawString(t, x, y);
        g.setFont(old);
    }

    /** Teks rata tengah yang otomatis mengecil bila terlalu lebar (UI responsif). */
    public static void fitCenter(Graphics2D g, String t, int cx, int y, int maxW, int size) {
        t = model.I18n.t(t);
        Font old = g.getFont();
        g.setFont(font(fitSize(g, t, size, maxW)));
        centerText(g, t, cx, y);
        g.setFont(old);
    }

    /** Teks ber-outline rata tengah yang otomatis mengecil bila terlalu lebar. */
    public static void fitOutlineCenter(Graphics2D g, String t, int cx, int y, int maxW, int size,
                                        Color fill, Color outline, int th) {
        t = model.I18n.t(t);
        Font old = g.getFont();
        g.setFont(font(fitSize(g, t, size, maxW)));
        outlineCenter(g, t, cx, y, fill, outline, th);
        g.setFont(old);
    }

    /** Teks ber-outline rata kiri yang otomatis mengecil bila terlalu lebar. */
    public static void fitOutlineText(Graphics2D g, String t, int x, int y, int maxW, int size,
                                      Color fill, Color outline, int th) {
        t = model.I18n.t(t);
        Font old = g.getFont();
        g.setFont(font(fitSize(g, t, size, maxW)));
        outlineText(g, t, x, y, fill, outline, th);
        g.setFont(old);
    }

    public static void outlineText(Graphics2D g, String t, int x, int y, Color fill, Color outline, int th) {
        t = model.I18n.t(t);
        g.setColor(outline);
        for (int dx = -th; dx <= th; dx += th) {
            for (int dy = -th; dy <= th; dy += th) {
                if (dx != 0 || dy != 0) g.drawString(t, x + dx, y + dy);
            }
        }
        g.setColor(fill);
        g.drawString(t, x, y);
    }

    public static void outlineCenter(Graphics2D g, String t, int cx, int y, Color fill, Color outline, int th) {
        t = model.I18n.t(t);
        int w = g.getFontMetrics().stringWidth(t);
        outlineText(g, t, cx - w / 2, y, fill, outline, th);
    }

    /** Latar semua layar menu: foto pulau yang diburamkan dengan nuansa teal #1f898b + garis cahaya halus. */
    public static void arcadeBackground(Graphics2D g, long tick) {
        int W = ScreenPanel.W, H = ScreenPanel.H;
        BufferedImage bg = AssetManager.image("/assets/ui/panel_bg.jpg");
        if (bg != null) {
            g.drawImage(bg, 0, 0, W, H, null);
        } else {
            g.setPaint(new GradientPaint(0, 0, Theme.TEAL_DEEP, 0, H, Theme.TEAL));
            g.fillRect(0, 0, W, H);
            g.setPaint(null);
        }
        g.setColor(new Color(255, 255, 255, 12));
        for (int i = 0; i < 10; i++) {
            int x = (int) ((i * 120 + tick * 1.5) % 1300) - 140;
            g.fillPolygon(new Polygon(new int[]{x, x + 26, x - 90, x - 116}, new int[]{0, 0, H, H}, 4));
        }
    }

    // ------------------------------------------------------------------ tombol bergambar
    public static final int PARA = 0, RECT = 1, SQUARE = 2;
    private static final String[] BTN_PREFIX = {"para", "rect", "sq"};

    /** Gambar tombol: normal = teal polos (varian 3), terpilih = putih berhias (varian 4). */
    private static BufferedImage btnImage(int shape, boolean selected) {
        return AssetManager.image("/assets/ui/btn/" + BTN_PREFIX[shape] + (selected ? 4 : 3) + ".png");
    }

    private static final Map<BufferedImage, BufferedImage> SHADOWS = new java.util.IdentityHashMap<>();

    /** Siluet hitam transparan dari sebuah gambar (untuk bayangan tombol). */
    private static synchronized BufferedImage shadowOf(BufferedImage img) {
        return SHADOWS.computeIfAbsent(img, im -> {
            BufferedImage out = new BufferedImage(im.getWidth(), im.getHeight(), BufferedImage.TYPE_INT_ARGB);
            new java.awt.image.RescaleOp(new float[]{0f, 0f, 0f, 0.30f}, new float[]{0, 0, 0, 0}, null).filter(im, out);
            return out;
        });
    }

    /** Menggambar gambar dengan interpolasi halus ke kotak (x, y, w, h). */
    public static void drawSmooth(Graphics2D g, BufferedImage img, double x, double y, double w, double h) {
        Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(img, (int) Math.round(x), (int) Math.round(y), (int) Math.round(w), (int) Math.round(h), null);
        if (old != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old);
    }

    /**
     * Tombol bergambar (aset desain pemilik). Teks otomatis mengecil bila terlalu lebar.
     *
     * @param shape    {@link #PARA} jajar genjang, {@link #RECT} persegi panjang, {@link #SQUARE} kotak kecil
     * @param label    teks tombol (boleh kosong untuk tombol ikon)
     * @param selected true = tampilan terpilih/disorot (putih); false = normal (teal)
     * @param enabled  false = tampil redup
     */
    public static void imageButton(Graphics2D g, int shape, double x, double y, double w, double h,
                                   String label, int fontSize, boolean selected, boolean enabled) {
        BufferedImage img = btnImage(shape, selected);
        java.awt.Composite oc = g.getComposite();
        if (!enabled) g.setComposite(java.awt.AlphaComposite.SrcOver.derive(0.45f));
        if (img != null) {
            BufferedImage sh = shadowOf(img);                                // bayangan lembut mengikuti bentuk tombol
            if (sh != null) drawSmooth(g, sh, x + 3, y + 5, w, h);
            drawSmooth(g, img, x, y, w, h);
        }
        else {
            g.setColor(selected ? Color.WHITE : Theme.TEAL);
            g.fillRoundRect((int) x, (int) y, (int) w, (int) h, 16, 16);
        }
        if (label != null && !label.isEmpty()) {
            String t = model.I18n.t(label);
            int maxW = (int) (w * (shape == SQUARE ? 0.8 : selected ? 0.56 : 0.62));
            Font old = g.getFont();
            int size = fontSize;
            Font f;
            boolean digits = hasDigits(t);
            do {
                f = digits ? new Font("Arial Black", Font.BOLD, size) : kenia(size);
                size--;
            } while (size > 7 && g.getFontMetrics(f).stringWidth(t) > maxW);
            g.setFont(f);
            double cx = x + w / 2 + (shape == PARA ? 4 : 0) + (selected && shape != SQUARE ? w * 0.035 : 0);   // hindari hiasan di kiri tombol putih
            int baseline = (int) (y + h / 2 + g.getFontMetrics().getAscent() / 2 - 2);
            if (selected) {
                g.setColor(Theme.TEAL_DEEP);
                g.drawString(t, (int) (cx - g.getFontMetrics().stringWidth(t) / 2), baseline);
            } else {
                outlineText(g, t, (int) (cx - g.getFontMetrics().stringWidth(t) / 2), baseline, Theme.WHITE, new Color(4, 50, 52), 1);
            }
            g.setFont(old);
        }
        g.setComposite(oc);
    }
}
