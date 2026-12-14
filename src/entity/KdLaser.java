package entity;

import assets.HdSprites;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;

/** Skill 1 KANG DM: laser biru dari HP. */
public class KdLaser extends Projectile {
    private static final String ID = "kang_dm";
    private static final double TIP_X = SkillTuning.KD_LASER_X, TIP_Y = SkillTuning.KD_LASER_Y;
    private static final int LIFE = 66, HOLD = 52;
    private final int dir;
    private final double ox, oy, dmg;
    private int t;

    public KdLaser(Fighter owner, int dir, double dmg) {
        super(owner.x, owner.y, 0, 0, owner);
        this.dir = dir;
        this.dmg = dmg;
        this.ox = owner.x + dir * TIP_X;
        this.oy = owner.y - TIP_Y;
    }

    private double len() {
        double lim = dir > 0 ? Fighter.ARENA_W + 30 - ox : ox + 30;
        return lim * Math.min(1.0, t / 7.0);
    }

    @Override
    public void update(Fighter target) {
        t++;
        if (t > LIFE) {
            alive = false;
            return;
        }
        if (t >= 2 && t <= HOLD && (t - 2) % 6 == 0) {
            double len = len();
            double x1 = dir > 0 ? ox : ox - len;
            Rectangle2D.Double box = new Rectangle2D.Double(x1, oy - 34, len, 68);
            if (logic.Collision.overlaps(box, target.hurtbox())) {
                boolean first = t == 2 || t == 8;
                target.takeHit(first ? 8 : dmg * 0.3, dir, first ? 6 : 2.5, first ? 16 : 9);
            }
        }
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        double len = len();
        if (len < 4) return;
        float a = t > HOLD ? Math.max(0f, 1f - (t - HOLD) / (float) (LIFE - HOLD)) : 1f;
        double pulse = 0.93 + 0.07 * Math.sin(tick * 0.9);
        Shape oc = g.getClip();
        double cx = dir > 0 ? ox : ox - len;
        g.clip(new Rectangle2D.Double(cx, 0, len, Fighter.GROUND_Y + 60));
        double headW = HdSprites.width(ID, "fx_laser_head");
        HdSprites.draw(g, ID, "fx_laser_head", ox, oy, dir < 0, 1, pulse, 0, a);
        double pos = headW - 6;
        int i = 0;
        double endW = HdSprites.width(ID, "fx_laser_end");
        while (pos < len + 40) {
            String nm = (i++ % 2 == 0) ? "fx_laser_mid1" : "fx_laser_mid2";
            double w = HdSprites.width(ID, nm);
            HdSprites.draw(g, ID, nm, ox + dir * pos, oy, dir < 0, 1, pulse, 0, a);
            pos += Math.max(20, w - 4);
        }
        g.setClip(oc);
        if (len >= Fighter.ARENA_W - 80 || t > 8) {                    // semburan di ujung (dinding / musuh)
            double ex = dir > 0 ? Math.min(Fighter.ARENA_W - 8, ox + len - 20) : Math.max(8, ox - len + 20);
            double r = 46 + 6 * Math.sin(tick * 0.8);
            g.setPaint(new RadialGradientPaint((float) ex, (float) oy, (float) r, new float[]{0f, 0.4f, 1f},
                    new Color[]{new Color(255, 255, 255, (int) (230 * a)), new Color(110, 220, 255, (int) (150 * a)), new Color(60, 160, 255, 0)}));
            g.fill(new Ellipse2D.Double(ex - r, oy - r, r * 2, r * 2));
        }
        double sr = 34 + 8 * Math.sin(tick * 0.9);                      // kilau di HP
        g.setPaint(new RadialGradientPaint((float) ox, (float) oy, (float) sr, new float[]{0f, 0.5f, 1f},
                new Color[]{new Color(255, 255, 255, (int) (230 * a)), new Color(120, 230, 255, (int) (140 * a)), new Color(60, 170, 255, 0)}));
        g.fill(new Ellipse2D.Double(ox - sr, oy - sr, sr * 2, sr * 2));
    }
}
