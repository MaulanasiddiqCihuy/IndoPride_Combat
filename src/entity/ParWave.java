package entity;

import assets.HdSprites;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/** Skill 2 PARORO: gelombang suara dari teriakan; musuh terpental dan terkena damage. */
public class ParWave extends Projectile {
    private static final String ID = "paroro";
    private final int dir;
    private final double ox, oy, dmg;
    private double wx;
    private int t;
    private boolean hit;

    public ParWave(Fighter owner, int dir, double dmg) {
        super(owner.x, owner.y, 0, 0, owner);
        this.dir = dir;
        this.dmg = dmg;
        this.ox = owner.x + dir * 40;
        this.oy = owner.y - 82 * Fighter.VK;
        this.wx = ox;
    }

    @Override
    public void update(Fighter target) {
        t++;
        wx += dir * 12;
        if (t > 54 || wx < -80 || wx > Fighter.ARENA_W + 80) {
            alive = false;
            return;
        }
        if (!hit) {
            Rectangle2D.Double box = new Rectangle2D.Double(wx - 50, oy - 70, 100, 140);
            if (logic.Collision.overlaps(box, target.hurtbox())) {
                hit = true;
                if (target.takeHit(dmg * 1.5, dir, 22, 24)) target.vy = -9;     // terpental
            }
        }
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        float a = t > 40 ? Math.max(0f, (54 - t) / 14f) : 1f;
        int fr = Math.min(7, 1 + t / 5);
        for (int i = 0; i < 3; i++) {
            double px = wx - dir * i * 46;
            if ((px - ox) * dir < 0) continue;
            int f = Math.max(0, Math.min(7, fr - i));
            HdSprites.draw(g, ID, "fx_wave_" + f, px, oy, dir < 0, 1.15, 1.15, 0, a * (1f - i * 0.28f));
        }
    }
}
