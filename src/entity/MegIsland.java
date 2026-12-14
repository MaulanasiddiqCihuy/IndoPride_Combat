package entity;

import assets.HdSprites;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;

/** Skill 2 Megachan: pulau melayang kecil muncul di atas musuh, membesar lalu jatuh (damage + stun). */
public class MegIsland extends Projectile {
    private static final String ID = "megachan";
    private static final int GROW = 56, DROP = 18, IMPACT = GROW + 8 + DROP, END = IMPACT + 70;
    private double ix;
    private int t;
    private final Puffs dust = new Puffs();
    private final double dmg;

    public MegIsland(Fighter owner, Fighter foe) {
        super(foe.x, Fighter.GROUND_Y, 0, 0, owner);
        this.ix = foe.x;
        this.dmg = owner.skill2Damage();
    }

    private double scale() {
        return 0.16 + 0.62 * Math.min(1.0, t / (double) GROW);
    }

    private double iy() {
        double top = Fighter.GROUND_Y - 360;
        if (t < GROW + 8) return top + Math.sin(t * 0.2) * 4;
        double k = Math.min(1.0, (t - GROW - 8) / (double) DROP);
        return top + (Fighter.GROUND_Y - 95 - top) * k * k;
    }

    @Override
    public void update(Fighter target) {
        t++;
        if (t < GROW) ix += Math.max(-3.5, Math.min(3.5, target.x - ix));
        if (t == IMPACT) {
            dust.add(ix, Fighter.GROUND_Y, 26, 6, 40, 200);
            if (Math.abs(target.x - ix) < 150 && target.y > Fighter.GROUND_Y - 130) {
                int dir = target.x >= ix ? 1 : -1;
                if (target.takeHit(dmg * 1.9, dir, 9, 80)) target.stun(80);
            }
        }
        if (t > IMPACT && t % 4 == 0 && t < IMPACT + 18) dust.add(ix + (t % 8 == 0 ? 70 : -70), Fighter.GROUND_Y, 3, 3, 26, 200);
        dust.update();
        if (t > END) alive = false;
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        float a = t > END - 22 ? Math.max(0f, (END - t) / 22f) : 1f;
        if (t < IMPACT) {                                       // bayangan di tanah makin besar
            double w = 40 + 260 * Math.min(1.0, t / (double) IMPACT);
            g.setColor(new Color(0, 0, 0, (int) (30 + 70 * Math.min(1.0, t / (double) IMPACT))));
            g.fill(new Ellipse2D.Double(ix - w / 2, Fighter.GROUND_Y - 4, w, 16));
        }
        double s = scale();
        HdSprites.draw(g, ID, "fx_island_4", ix, iy(), false, s, s, 0, a * (t < 10 ? t / 10f : 1f));
        dust.draw(g);
    }
}
