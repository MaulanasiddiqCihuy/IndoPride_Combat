package entity;

import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/** Skill 3 Megachan: teks "Hei polisi jangan intimidasi rakyatku" melesat seperti laser (damage + slow). */
public class MegTextLaser extends Projectile {
    private static final String TEXT = "HEI POLISI JANGAN INTIMIDASI RAKYATKU   ";
    private final int dir;
    private final double ox, oy, dmg;
    private double head;
    private int t, hitT = -1;
    private boolean hit;

    public MegTextLaser(Fighter owner, int dir, double dmg) {
        super(owner.x, owner.y, 0, 0, owner);
        this.dir = dir;
        this.dmg = dmg;
        this.ox = owner.x + dir * 34 * Fighter.VK;
        this.oy = owner.y - 82 * Fighter.VK;
    }

    @Override
    public void update(Fighter target) {
        t++;
        double lim = dir > 0 ? Fighter.ARENA_W + 30 - ox : ox + 30;
        if (hitT < 0) {
            head = Math.min(lim, head + 30);
            double tip = ox + dir * head;
            var hb = target.hurtbox();
            boolean reached = dir > 0 ? tip >= hb.getMinX() : tip <= hb.getMaxX();
            if (reached && hb.getMaxY() > oy - 30 && hb.getMinY() < oy + 30) {
                hitT = t;
                hit = true;
                if (target.takeHit(dmg * 1.6, dir, 7, 16)) target.slowTime = 240;      // musuh jadi lambat 4 detik
            } else if (head >= lim) {
                hitT = t;
            }
        }
        if (hitT >= 0 && t - hitT > 50) alive = false;
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        if (head < 4) return;
        float a = hitT >= 0 ? Math.max(0f, 1f - (t - hitT) / 50f) : 1f;
        double x1 = dir > 0 ? ox : ox - head;
        double th = 44 + 4 * Math.sin(tick * 0.7);
        Shape band = new RoundRectangle2D.Double(x1, oy - th / 2, head, th, th, th);
        g.setPaint(new GradientPaint(0, (float) (oy - th / 2), new Color(255, 230, 120, (int) (240 * a)), 0, (float) (oy + th / 2), new Color(255, 170, 40, (int) (240 * a))));
        g.fill(band);
        g.setColor(new Color(255, 250, 200, (int) (170 * a)));
        g.fill(new RoundRectangle2D.Double(x1, oy - th * 0.22, head, th * 0.44, th * 0.44, th * 0.44));
        Shape oc = g.getClip();
        g.clip(new Rectangle2D.Double(x1, oy - th / 2, head, th));
        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        int tw = g.getFontMetrics().stringWidth(TEXT);
        double off = (tick * 12) % tw;
        g.setColor(new Color(120, 50, 0, (int) (255 * a)));
        for (double px = x1 - tw + (dir > 0 ? off : -off); px < x1 + head + tw; px += tw) g.drawString(TEXT, (int) px, (int) (oy + 6));
        g.setClip(oc);
        double hx = ox + dir * head;                              // cincin cahaya di ujung
        g.setColor(new Color(255, 240, 160, (int) (230 * a)));
        g.setStroke(new java.awt.BasicStroke(3f));
        for (int i = 0; i < 3; i++) g.draw(new Ellipse2D.Double(hx - 8 - i * 6 * dir - (i * 3), oy - 26 - i * 6, 16 + i * 6, 52 + i * 12));
        if (hit) {                                                // percikan saat mengenai musuh
            double r = 18 + (t - hitT) * 2.4;
            g.setColor(new Color(255, 255, 220, (int) (220 * a)));
            g.fill(new Ellipse2D.Double(hx - r / 2, oy - r / 2, r, r));
        }
    }
}
