package ui;

import assets.FrameAnimation;
import assets.Sfx;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import main.Main;

/**
 * Layar loading singkat setelah login berhasil, sebelum masuk ke menu utama.
 * Latar memutar animasi "LOADING BEGREAK" (frame di assets/ui/bg_loading); yang tampil hanya bar loading,
 * persentase, dan teks tahap loading.
 */
// ATRIBUSI AI (Claude): seluruh kelas ini (layar loading) dibuat dengan bantuan AI; latar animasi dan frame
//   dari aset pemilik proyek.
public class LoadingPanel extends ScreenPanel {
    private static final int DURATION = 240;     // ~4 detik (60 FPS)
    private static final String[] STEPS = {
        "MEMERIKSA AKUN...", "MEMUAT PROFIL PEMAIN...", "MENYIAPKAN KARAKTER...", "MENYIAPKAN ARENA...", "SIAP BERTARUNG!"
    };
    private final FrameAnimation bgAnim = new FrameAnimation("/assets/ui/bg_loading");

    @Override
    public void onShow() {
        super.onShow();
        bgAnim.restart();
        Sfx.track("music_loading");
    }

    @Override
    public void onHide() {
        super.onHide();
        Sfx.track(null);
    }

    @Override
    protected void update() {
        if (tick >= DURATION) {
            Sfx.play("loading_done");
            Main.showMenuAfterLogin();
        }
    }

    @Override
    protected void draw(Graphics2D g) {
        BufferedImage bg = bgAnim.frame();
        if (bg != null) g.drawImage(bg, 0, 0, W, H, null);
        else UI.arcadeBackground(g, tick);

        // bayangan gelap di bawah supaya teks dan bar terbaca di atas gambar apa pun
        g.setPaint(new GradientPaint(0, H - 150, new Color(2, 24, 26, 0), 0, H, new Color(2, 24, 26, 215)));
        g.fillRect(0, H - 150, W, 150);
        g.setPaint(null);

        double p = Math.min(1.0, tick / (double) DURATION);
        double eased = p < 0.5 ? 2 * p * p : 1 - Math.pow(-2 * p + 2, 2) / 2;

        int idx = Math.min(STEPS.length - 1, (int) (p * STEPS.length));
        g.setFont(UI.kenia(26));
        UI.outlineCenter(g, STEPS[idx], W / 2, H - 70, Theme.WHITE, new Color(3, 40, 42), 2);

        int bw = 520, bh = 22, bx = (W - bw) / 2, by = H - 50;
        g.setColor(new Color(3, 40, 42, 220));
        g.fillRoundRect(bx, by, bw, bh, bh, bh);
        int fw = (int) ((bw - 6) * eased);
        if (fw > 0) {
            int w = Math.max(fw, bh - 6);
            g.setPaint(new GradientPaint(0, by, new Color(0x5fd0d2), 0, by + bh, Theme.TEAL));
            g.fill(new RoundRectangle2D.Double(bx + 3, by + 3, w, bh - 6, bh - 6, bh - 6));
            g.setPaint(null);
            java.awt.Composite oc = g.getComposite();
            g.setComposite(AlphaComposite.SrcOver.derive(0.35f));
            g.setColor(Color.WHITE);
            g.fill(new RoundRectangle2D.Double(bx + 6, by + 5, Math.max(4, w - 6), 4, 4, 4));
            g.setComposite(oc);
        }
        g.setColor(new Color(255, 255, 255, 200));
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(bx, by, bw, bh, bh, bh);
        g.setStroke(new BasicStroke(1));
        g.setFont(UI.font(13));
        g.setColor(Theme.WHITE);
        UI.centerText(g, (int) (eased * 100) + "%", bx + bw + 34, by + 16);
    }
}
