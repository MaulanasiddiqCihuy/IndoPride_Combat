package entity;

import assets.GufronSprites;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * Skill 2 Mamang Gufron: 4 bidadari muncul di sekitar musuh (pengecoh),
 * api di ujung tongkat membesar lalu menembakkan laser lurus ke musuh, diakhiri ledakan.
 */
public class AngelLaser extends Projectile {
    private static final int FIRE = 42, BEAM_END = 62, LIFE = 76;
    private static final double TIP_X = 92, TIP_Y = 64;                  // ujung tongkat relatif ke kaki
    private static final double[][] ANGEL_POS = {{-88, -104}, {-46, -168}, {50, -170}, {92, -108}};
    private final int dir;
    private final double dmg;
    private int t;
    private boolean hit;
    private double endX, foeX, foeY;

    public AngelLaser(Fighter owner, int dir, double dmg) {
        super(owner.x, owner.y, 0, 0, owner);
        this.dir = dir;
        this.dmg = dmg;
        this.endX = dir > 0 ? Fighter.ARENA_W : 0;
    }

    @Override
    public void update(Fighter target) {
        t++;
        foeX = target.x;
        foeY = target.y;
        if (t < FIRE && owner.state != Fighter.State.SKILL2) {   // Gufron terkena serangan sebelum menembak
            alive = false;
            return;
        }
        if (t == FIRE) {
            double tx = owner.x + dir * TIP_X;
            Rectangle2D.Double beam = new Rectangle2D.Double(Math.min(tx, endX), owner.y - TIP_Y - 14,
                    Math.abs(endX - tx), 28);
            if (logic.Collision.overlaps(beam, target.hurtbox())) {
                hit = true;
                endX = target.x;
                target.takeHit(dmg, dir, 17, 40);
            }
        }
        if (t >= LIFE) alive = false;
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        Composite oc = g.getComposite();
        // ---- bidadari pengecoh: sheet "UNTUK MUSUH" digambar di atas posisi musuh
        if (t >= 4 && t < LIFE - 4) {
            float a = Math.min(1f, (t - 4) / 6f);
            if (t > BEAM_END) a = Math.max(0f, 1f - (t - BEAM_END) / 10f);
            int fr = Math.min(4, (t - 4) * 5 / 40);
            GufronSprites.draw(g, "e2_" + fr, foeX, foeY + 4, false, 1.35, a);
        }
        double tipX = owner.x + dir * TIP_X, tipY = owner.y - TIP_Y;
        // ---- laser
        if (t >= FIRE && t < BEAM_END) {
            double k = (t - FIRE) / (double) (BEAM_END - FIRE);
            double th = (26 * (1 - k * 0.55)) + Math.sin(tick * 0.9) * 3;
            double x1 = Math.min(tipX, endX), w = Math.abs(endX - tipX);
            g.setColor(new Color(255, 110, 20, 120));
            g.fill(new Rectangle2D.Double(x1, tipY - th * 0.75, w, th * 1.5));
            g.setColor(new Color(255, 170, 40, 210));
            g.fill(new Rectangle2D.Double(x1, tipY - th * 0.5, w, th));
            g.setColor(new Color(255, 240, 170));
            g.fill(new Rectangle2D.Double(x1, tipY - th * 0.22, w, th * 0.44));
            g.setColor(Color.WHITE);
            g.fill(new Rectangle2D.Double(x1, tipY - th * 0.08, w, th * 0.16));
            glow(g, tipX, tipY, th * 1.9, new Color(255, 190, 60), 230);
            glow(g, endX, tipY, th * 2.2, new Color(255, 140, 30), 230);
            g.setColor(new Color(255, 250, 220));
            star(g, endX, tipY, th * 1.5, th * 0.5);
        }
        // ---- ledakan di musuh
        if (hit && t >= FIRE && t < LIFE) {
            int bt = t - FIRE;
            float a = bt > 24 ? Math.max(0f, 1f - (bt - 24) / 10f) : 1f;
            double sc = 0.5 + Math.min(bt, 10) * 0.035;
            GufronSprites.draw(g, bt < 14 ? "boom_0" : "boom_1", foeX, foeY + 6, false, sc, a);
        }
        g.setComposite(oc);
    }

    private void glow(Graphics2D g, double cx, double cy, double r, Color c, int a) {
        Color c0 = new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
        Color c1 = new Color(c.getRed(), c.getGreen(), c.getBlue(), 0);
        g.setPaint(new RadialGradientPaint((float) cx, (float) cy, (float) Math.max(1, r), new float[]{0f, 1f},
                new Color[]{c0, c1}));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
    }

    private void star(Graphics2D g, double cx, double cy, double r1, double r2) {
        Path2D.Double p = new Path2D.Double();
        int n = 8;
        for (int i = 0; i < n * 2; i++) {
            double ang = Math.PI * i / n;
            double r = (i % 2 == 0) ? r1 : r2;
            double px = cx + Math.cos(ang) * r, py = cy + Math.sin(ang) * r;
            if (i == 0) p.moveTo(px, py);
            else p.lineTo(px, py);
        }
        p.closePath();
        g.fill(p);
    }
}
