package assets;

import entity.Fighter;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import model.CharacterData;

/**
 * Pintu gambar untuk semua karakter.
 * Jika file Pixel Art tersedia di src/assets, gambar itu yang dipakai.
 * Jika tidak ada, otomatis memakai Stickman. Jadi upgrade tinggal menaruh gambar.
 *
 *   Sprite  : /assets/sprites/<id>/<state>.png   (idle, walk, jump, crouch, attack,
 *             skill1, skill2, block, hit, victory, defeat) - gambar menghadap KANAN
 *   Portrait: /assets/portraits/<id>.png
 */
public class FighterRenderer {
    private static final StickmanRenderer STICK = new StickmanRenderer();
    private static final int SPRITE_HEIGHT = 140;   // tinggi sprite di layar (piksel)

    public static void draw(Graphics2D g, Fighter f, long tick) {
        AffineTransform keep = g.getTransform();
        g.translate(f.x, f.y);                                   // semua karakter sedikit diperkecil (Fighter.VK)
        g.scale(Fighter.VK, Fighter.VK);
        g.translate(-f.x, -f.y);
        if (f.silhouette > 0) drawSilhouette(g, f, tick);
        else drawBody(g, f, tick);
        if (f.state == Fighter.State.DEFEAT) groundDust(g, f);
        if (f.stunFx > 0 && f.state == Fighter.State.HIT) stunStars(g, f, tick);
        if (f.pinTime > 0) pinShield(g, f, tick);
        if (f.slowTime > 0) slowMark(g, f, tick);
        if (f.downFx > 0) downMark(g, f, tick);
        if (f.surpriseFx > 0) surpriseMark(g, f, tick);
        g.setTransform(keep);
    }

    /** Efek KAGET (CC tinggi): tanda seru besar bergetar di atas kepala + garis kejut. */
    private static void surpriseMark(Graphics2D g, Fighter f, long tick) {
        double hy = f.y - f.data.bodyH - 34;
        float a = f.surpriseFx < 10 ? f.surpriseFx / 10f : 1f;
        double sh = Math.sin(tick * 1.3) * 2.5;                                   // getar
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(255, 210, 40, (int) (235 * a)));
        for (int i = -2; i <= 2; i++) {                                           // garis kejut menyebar
            double ang = -Math.PI / 2 + i * 0.42;
            g.drawLine((int) (f.x + Math.cos(ang) * 24), (int) (hy + 14 + Math.sin(ang) * 24),
                       (int) (f.x + Math.cos(ang) * 36), (int) (hy + 14 + Math.sin(ang) * 36));
        }
        g.setFont(g.getFont().deriveFont(java.awt.Font.BOLD, 30f));
        g.setColor(new Color(0, 0, 0, (int) (200 * a)));
        g.drawString("!!", (int) (f.x - 15 + sh) + 2, (int) hy + 2);
        g.setColor(new Color(230, 40, 40, (int) (255 * a)));
        g.drawString("!!", (int) (f.x - 15 + sh), (int) hy);
    }

    /** Efek "down": tiga garis gelap menetes di atas kepala (lesu). */
    private static void downMark(Graphics2D g, Fighter f, long tick) {
        double hy = f.y - f.data.bodyH * 0.92;
        float a = f.downFx < 14 ? f.downFx / 14f : 1f;
        g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = -1; i <= 1; i++) {
            double len = 16 + 4 * Math.sin(tick * 0.25 + i);
            g.setColor(new Color(40, 60, 150, (int) (230 * a)));
            g.drawLine((int) (f.x + i * 12), (int) hy - 4, (int) (f.x + i * 12), (int) (hy - 4 + len));
        }
        g.setFont(g.getFont().deriveFont(java.awt.Font.BOLD, 12f));
        g.setColor(new Color(120, 150, 255, (int) (230 * a)));
        g.drawString("DOWN", (int) f.x - 20, (int) hy - 8);
    }

    /** Musuh berubah menjadi bayangan hitam (skill Mulyono). */
    private static void drawSilhouette(Graphics2D g, Fighter f, long tick) {
        BufferedImage buf = new BufferedImage(420, 440, BufferedImage.TYPE_INT_ARGB);
        Graphics2D bg = buf.createGraphics();
        bg.setRenderingHints(g.getRenderingHints());
        bg.translate(210 - f.x, 400 - f.y);
        drawBody(bg, f, tick);
        bg.setTransform(new AffineTransform());
        bg.setComposite(java.awt.AlphaComposite.SrcAtop);
        bg.setColor(new Color(10, 8, 18));
        bg.fillRect(0, 0, 420, 440);
        bg.dispose();
        g.drawImage(buf, (int) f.x - 210, (int) f.y - 400, null);
        g.setColor(new Color(220, 255, 220));                                     // mata menyala
        double hy = f.y - f.data.bodyH * 0.85;
        g.fill(new Ellipse2D.Double(f.x - 9, hy, 5, 4));
        g.fill(new Ellipse2D.Double(f.x + 4, hy, 5, 4));
    }

    /** Debu saat karakter jatuh KO ke tanah. */
    private static void groundDust(Graphics2D g, Fighter f) {
        int t = f.stateTime;
        if (t < 10 || t > 60) return;
        double k = (t - 10) / 50.0;
        for (int i = 0; i < 6; i++) {
            double dir = (i % 2 == 0 ? 1 : -1);
            double px = f.x + dir * (10 + 55 * k * (0.4 + i * 0.12)), r = 6 + 20 * k + i * 2;
            double py = f.y - 4 - 14 * k * (i % 3);
            g.setColor(new Color(190, 175, 150, (int) (150 * (1 - k))));
            g.fill(new Ellipse2D.Double(px - r, py - r * 0.7, r * 2, r * 1.4));
        }
    }

    private static void slowMark(Graphics2D g, Fighter f, long tick) {
        double hy = f.y - f.data.bodyH - 14;
        float a = f.slowTime < 20 ? f.slowTime / 20f : 1f;
        g.setFont(g.getFont().deriveFont(java.awt.Font.BOLD, 13f));
        g.setColor(new Color(110, 200, 255, (int) (240 * a)));
        g.drawString("SLOW", (int) f.x - 18, (int) hy - (f.stunFx > 0 ? 14 : 0));
        g.setStroke(new BasicStroke(2f));
        g.draw(new Ellipse2D.Double(f.x - 20, f.y - 6, 40, 10));
    }

    /** Efek STUN: bintang berputar di atas kepala. */
    private static void stunStars(Graphics2D g, Fighter f, long tick) {
        double hy = f.y - f.data.bodyH - 12;
        float a = f.stunFx < 12 ? f.stunFx / 12f : 1f;
        for (int i = 0; i < 4; i++) {
            double ang = tick * 0.2 + i * Math.PI / 2;
            double px = f.x + Math.cos(ang) * 30, py = hy + Math.sin(ang) * 8;
            double r = 8 + (Math.sin(ang) > 0 ? 2 : 0);
            java.awt.geom.Path2D.Double star = new java.awt.geom.Path2D.Double();
            for (int k = 0; k < 10; k++) {
                double aa = -Math.PI / 2 + k * Math.PI / 5, rr = (k % 2 == 0) ? r : r * 0.45;
                double sx = px + Math.cos(aa) * rr, sy = py + Math.sin(aa) * rr;
                if (k == 0) star.moveTo(sx, sy);
                else star.lineTo(sx, sy);
            }
            star.closePath();
            g.setColor(new Color(255, 225, 60, (int) (255 * a)));
            g.fill(star);
            g.setColor(new Color(220, 120, 20, (int) (255 * a)));
            g.setStroke(new BasicStroke(1.5f));
            g.draw(star);
        }
        g.setFont(g.getFont().deriveFont(java.awt.Font.BOLD, 13f));
        g.setColor(new Color(255, 240, 120, (int) (230 * a)));
        g.drawString("STUN", (int) f.x - 18, (int) hy - 14);
    }

    /** Perisai hijau yang mengurung musuh saat nyangkut di dinding (laser Dr T1rt4 fase 3). */
    private static void pinShield(Graphics2D g, Fighter f, long tick) {
        double h = f.data.bodyH * Fighter.VK;
        double r = h * 0.9 + 3 * Math.sin(tick * 0.25);
        float a = Math.min(1f, f.pinTime / 15f);                       // memudar di akhir
        Ellipse2D.Double o = new Ellipse2D.Double(f.x - r, f.y - h * 0.65 - r, r * 2, r * 2);
        java.awt.Stroke old = g.getStroke();
        g.setColor(new Color(90, 255, 80, (int) (70 * a)));
        g.fill(o);
        g.setStroke(new BasicStroke(9f));
        g.setColor(new Color(60, 220, 40, (int) (90 * a)));
        g.draw(o);
        g.setStroke(new BasicStroke(3f));
        g.setColor(new Color(200, 255, 140, (int) (240 * a)));
        g.draw(o);
        g.drawArc((int) (f.x - r * 0.75), (int) (f.y - h * 0.65 - r * 0.75), (int) (r * 1.5), (int) (r * 1.5),
                (int) (tick * 6 % 360), 70);                           // kilau berputar
        g.setStroke(old);
    }

    private static void drawBody(Graphics2D g, Fighter f, long tick) {
        if (f.data.isRat()) {                 // musuh Petualangan: tikus pixel-art
            RatRenderer.draw(g, f, tick);
            return;
        }
        if (f.data.hd && HdSprites.available(f.data.id())) {      // Mulyono / Megachan: sprite HD
            dashFx(g, f, tick);
            HdRenderer.draw(g, f, tick);
            return;
        }
        if (f.data.custom && GufronSprites.available()) {
            dashFx(g, f, tick);   // Mamang Gufron: sprite beranimasi
            GufronRenderer.draw(g, f, tick);
            return;
        }
        BufferedImage img = sprite(f);
        if (img == null) {
            STICK.draw(g, f, tick);
            return;
        }
        int h = SPRITE_HEIGHT;
        int w = img.getWidth() * h / img.getHeight();
        double sw = 44 - Math.min(24, (Fighter.GROUND_Y - f.y) * 0.15);
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(new Ellipse2D.Double(f.x - sw / 2, Fighter.GROUND_Y - 5, sw, 10));

        Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        int top = (int) f.y - h;
        if (f.facingRight) {
            g.drawImage(img, (int) f.x - w / 2, top, w, h, null);
        } else {
            g.drawImage(img, (int) f.x + w / 2, top, -w, h, null);   // lebar negatif = dibalik
        }
        if (old != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old);
    }

    /** Garis kecepatan + debu saat dash / lari (semua karakter). */
    static void dashFx(Graphics2D g, Fighter f, long tick) {
        if (f.dashTime <= 0 && !f.running) return;
        int dir = f.dashTime > 0 ? f.dashDir : (f.vx >= 0 ? 1 : -1);
        float a = f.dashTime > 0 ? 0.8f : 0.35f;
        for (int i = 0; i < 4; i++) {
            double ly = f.y - 18 - i * 22 - ((tick + i * 5) % 6);
            double len = (f.dashTime > 0 ? 70 : 34) + ((tick * 7 + i * 13) % 26);
            double lx = f.x - dir * (26 + ((tick * 5 + i * 11) % 18));
            g.setColor(new Color(255, 255, 255, (int) (200 * a)));
            g.drawLine((int) lx, (int) ly, (int) (lx - dir * len), (int) ly);
        }
        if (f.y >= Fighter.GROUND_Y - 1) {
            for (int i = 0; i < 3; i++) {
                double ph = ((tick + i * 6) % 18) / 18.0;
                double r = 6 + ph * 12;
                g.setColor(new Color(214, 190, 150, (int) (150 * (1 - ph) * a / 0.8)));
                g.fill(new Ellipse2D.Double(f.x - dir * (18 + ph * 46) - r, f.y - 4 - r * 0.7 - ph * 8, r * 2, r * 1.4));
            }
        }
    }

    private static BufferedImage sprite(Fighter f) {
        String base = "/assets/sprites/" + f.data.id() + "/";
        BufferedImage img = AssetManager.image(base + f.state.name().toLowerCase() + ".png");
        if (img == null) img = AssetManager.image(base + "idle.png");
        return img;
    }

    /** Menggambar fighter dengan skala tertentu; (cx, baseY) = titik kaki di layar. */
    public static void drawScaled(Graphics2D g, Fighter f, long tick, double cx, double baseY, double scale) {
        AffineTransform old = g.getTransform();
        g.translate(cx, baseY);
        g.scale(scale, scale);
        g.translate(-f.x, -f.y);
        draw(g, f, tick);
        g.setTransform(old);
    }

    /** Potret karakter di dalam kotak (x, y, w, h): untuk grid pilih karakter dan HUD. */
    public static void drawPortrait(Graphics2D g, CharacterData d, int x, int y, int w, int h) {
        if (d.isRat()) {
            RatRenderer.drawPortrait(g, d, x, y, w, h);
            return;
        }
        Shape oldClip = g.getClip();
        g.clipRect(x, y, w, h);
        BufferedImage img = AssetManager.image("/assets/portraits/" + d.id() + ".png");
        if (img != null) {
            // potret HD: diperkecil berkualitas tinggi pada ukuran layar sebenarnya (tajam di jendela besar)
            SpriteCache.draw(g, img, 0, 0, x, y, false, w / (double) img.getWidth(), 1, 1, 0, 1f);
        } else {
            Color c = d.color;
            g.setPaint(new GradientPaint(0, y, c.darker().darker(), 0, y + h, new Color(15, 15, 30)));
            g.fillRect(x, y, w, h);
            double cx = x + w / 2.0;
            double hr = h * 0.17;
            double hy = y + h * 0.40;
            BasicStroke thick = new BasicStroke((float) (h * 0.12), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
            BasicStroke thin = new BasicStroke((float) (h * 0.07), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
            Line2D sh = new Line2D.Double(cx - w * 0.26, y + h * 0.92, cx + w * 0.26, y + h * 0.92);
            Line2D neck = new Line2D.Double(cx, hy + hr, cx, y + h * 0.92);
            g.setStroke(thick);
            g.setColor(Color.BLACK);
            g.draw(sh);
            g.draw(neck);
            g.setStroke(thin);
            g.setColor(c);
            g.draw(sh);
            g.draw(neck);
            g.setColor(Color.BLACK);
            g.fill(new Ellipse2D.Double(cx - hr - 3, hy - hr - 3, hr * 2 + 6, hr * 2 + 6));
            g.setColor(c);
            g.fill(new Ellipse2D.Double(cx - hr, hy - hr, hr * 2, hr * 2));
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(cx + hr * 0.15, hy - hr * 0.25, hr * 0.5, hr * 0.5));
            g.fill(new Ellipse2D.Double(cx - hr * 0.65, hy - hr * 0.25, hr * 0.5, hr * 0.5));
            g.setColor(Color.BLACK);
            g.fill(new Ellipse2D.Double(cx + hr * 0.3, hy - hr * 0.12, hr * 0.22, hr * 0.22));
            g.fill(new Ellipse2D.Double(cx - hr * 0.5, hy - hr * 0.12, hr * 0.22, hr * 0.22));
        }
        g.setClip(oldClip);
        g.setStroke(new BasicStroke(1));
    }
}
