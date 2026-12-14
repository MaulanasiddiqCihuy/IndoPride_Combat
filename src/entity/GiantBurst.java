package entity;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.Random;

/** Ledakan cahaya saat DR T1RT4 berubah menjadi raksasa. */
public class GiantBurst extends Projectile {
    private int t;
    private final double cx, cy;

    public GiantBurst(Fighter owner) {
        super(owner.x, owner.y, 0, 0, owner);
        cx = owner.x;
        cy = owner.y - 90;
    }

    @Override
    public void update(Fighter target) {
        if (++t > 26) alive = false;
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        double k = t / 26.0;
        float a = (float) Math.max(0, 1 - k);
        double r = 60 + 260 * k;
        g.setPaint(new RadialGradientPaint((float) cx, (float) cy, (float) r, new float[]{0f, 0.45f, 1f},
                new Color[]{new Color(255, 250, 200, (int) (230 * a)), new Color(255, 160, 40, (int) (170 * a)), new Color(255, 80, 20, 0)}));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        Random rnd = new Random(11);
        Path2D.Double star = new Path2D.Double();
        int n = 16;
        for (int i = 0; i < n * 2; i++) {
            double ang = i * Math.PI / n + rnd.nextDouble() * 0.05;
            double rr = (i % 2 == 0 ? r * 1.1 : r * 0.45);
            double px = cx + Math.cos(ang) * rr, py = cy + Math.sin(ang) * rr;
            if (i == 0) star.moveTo(px, py);
            else star.lineTo(px, py);
        }
        star.closePath();
        g.setColor(new Color(255, 220, 90, (int) (120 * a)));
        g.fill(star);
        for (int i = 0; i < 14; i++) {                          // serpihan batu
            double ang = rnd.nextDouble() * Math.PI * 2, d = r * (0.5 + rnd.nextDouble());
            double px = cx + Math.cos(ang) * d, py = cy + Math.sin(ang) * d * 0.8 + 40 * k * k;
            g.setColor(new Color(110, 90, 70, (int) (220 * a)));
            g.fill(new Ellipse2D.Double(px - 5, py - 5, 10, 10));
        }
    }
}
