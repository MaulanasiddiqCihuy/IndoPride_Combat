package entity;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.Random;

/** Cairan hijau yang disemburkan dari mulut DR T1RT4 (versi raksasa: lebih besar & banyak). */
public class LiquidBeam extends Projectile {
    private final int dir;
    private final boolean big;
    private final double dmg, ox, oy, maxLen, thick;
    private final int life;
    private int t;
    private boolean hit;
    private final Random rnd = new Random(7);

    public LiquidBeam(Fighter owner, int dir, boolean big, double dmg) {
        super(owner.x, owner.y, 0, 0, owner);
        this.dir = dir;
        this.big = big;
        this.dmg = dmg;
        this.ox = owner.x + dir * (big ? SkillTuning.TIRTA_BIG_X : SkillTuning.TIRTA_BEAM_X);
        this.oy = owner.y - (big ? SkillTuning.TIRTA_BIG_Y : SkillTuning.TIRTA_BEAM_Y);
        this.maxLen = big ? 800 : 440;
        this.thick = big ? 96 : 40;
        this.life = big ? 44 : 30;
    }

    private double len() {
        double lim = dir > 0 ? Fighter.ARENA_W + 20 - ox : ox + 20;
        return Math.min(lim, maxLen * Math.min(1.0, t / 6.0));
    }

    @Override
    public void update(Fighter target) {
        t++;
        if (t > life) {
            alive = false;
            return;
        }
        double len = len();
        double x1 = dir > 0 ? ox : ox - len;
        Rectangle2D.Double box = new Rectangle2D.Double(x1, oy - thick * 0.6, len, thick * 1.2);
        if (big) box.setRect(x1, oy - 60, len, Fighter.GROUND_Y - oy + 60);   // semburan besar menyapu hingga tanah
        if (logic.Collision.overlaps(box, target.hurtbox())) {
            if (!hit) {
                hit = true;
                double wall = dir > 0 ? Fighter.ARENA_W - 60 : 60;
                boolean nearWall = Math.abs(wall - target.x) <= SkillTuning.TIRTA_WALL_RANGE;
                if (target.takeHit(dmg, dir, big ? 14 : 9, big ? 34 : 24) && big && nearWall) target.pin(wall);
            } else if (t % 8 == 0 && t < life - 4) {
                target.takeHit(big ? 4.5 : 2.2, dir, 2, 6);    // cairan menggerogoti
            }
        }
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        double len = len();
        if (len < 6) return;
        float fade = t > life - 8 ? Math.max(0f, (life - t) / 8f) : 1f;
        double ang0 = 0;
        int streams = big ? 5 : 1;
        for (int s = 0; s < streams; s++) {
            double ang = big ? 0.03 + s * 0.085 : 0;
            double th = s == 2 || !big ? thick : thick * 0.42;
            drawStream(g, tick, ang, th, len * (s == 2 || !big ? 1 : 0.86), fade);
        }
        // percikan di ujung
        double ex = ox + dir * len, ey = oy;
        double r = thick * (big ? 1.5 : 1.3);
        g.setPaint(new RadialGradientPaint((float) ex, (float) ey, (float) r, new float[]{0f, 0.5f, 1f},
                new Color[]{new Color(230, 255, 170, (int) (240 * fade)), new Color(110, 235, 60, (int) (170 * fade)), new Color(60, 200, 40, 0)}));
        g.fill(new Ellipse2D.Double(ex - r, ey - r, r * 2, r * 2));
        int drops = big ? 26 : 10;
        for (int i = 0; i < drops; i++) {
            double a = rnd.nextDouble() * Math.PI * 2, d = rnd.nextDouble() * r * 1.6;
            double px = ex + Math.cos(a) * d, py = ey + Math.sin(a) * d * 0.8;
            double rr = 2 + rnd.nextDouble() * (big ? 6 : 3.5);
            g.setColor(new Color(150, 255, 90, (int) (200 * fade)));
            g.fill(new Ellipse2D.Double(px - rr, py - rr, rr * 2, rr * 2));
        }
        // gelembung di mulut
        double mr = thick * (big ? 0.42 : 0.8);
        g.setColor(new Color(170, 255, 110, (int) (200 * fade)));
        g.fill(new Ellipse2D.Double(ox - mr * 0.5, oy - mr * 0.5, mr, mr));
    }

    private void drawStream(Graphics2D g, long tick, double ang, double th, double len, float fade) {
        int N = 24;
        Path2D.Double p = new Path2D.Double();
        double[] tx = new double[N + 1], ty = new double[N + 1], w = new double[N + 1];
        for (int i = 0; i <= N; i++) {
            double u = i / (double) N;
            double wob = Math.sin(tick * 0.55 + i * 0.9) * th * 0.12;
            double d = len * u;
            tx[i] = ox + dir * Math.cos(ang) * d;
            ty[i] = oy + Math.sin(ang) * d + wob;
            w[i] = th * (0.5 + 0.5 * Math.sin(Math.min(1, u * 1.6) * Math.PI / 2)) * (1 - 0.25 * u);
        }
        p.moveTo(tx[0], ty[0] - w[0] / 2);
        for (int i = 1; i <= N; i++) p.lineTo(tx[i], ty[i] - w[i] / 2);
        for (int i = N; i >= 0; i--) p.lineTo(tx[i], ty[i] + w[i] / 2);
        p.closePath();
        g.setColor(new Color(60, 205, 40, (int) (150 * fade)));
        g.fill(p);
        Path2D.Double q = new Path2D.Double();
        q.moveTo(tx[0], ty[0] - w[0] * 0.28);
        for (int i = 1; i <= N; i++) q.lineTo(tx[i], ty[i] - w[i] * 0.28);
        for (int i = N; i >= 0; i--) q.lineTo(tx[i], ty[i] + w[i] * 0.28);
        q.closePath();
        g.setColor(new Color(190, 255, 110, (int) (235 * fade)));
        g.fill(q);
        g.setColor(new Color(240, 255, 210, (int) (110 * fade)));
        g.setStroke(new BasicStroke((float) Math.max(1.5, th * 0.05)));
        for (int i = 1; i < N; i++) g.drawLine((int) tx[i - 1], (int) ty[i - 1], (int) tx[i], (int) ty[i]);
    }
}
