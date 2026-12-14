package entity;

import assets.HdSprites;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;

/** Skill 2 KANG DM: menunjuk musuh, tenda barak tentara jatuh menimpa lalu meledak. */
public class KdBarracks extends Projectile {
    private static final String ID = "kang_dm";
    private static final int LAND = 24, BOOM = 56, END = 122;
    private static final double S = 3.0;
    private double tx;
    private final double dmg;
    private final Fighter foe;
    private int t;

    public KdBarracks(Fighter owner, Fighter foe, double dmg) {
        super(owner.x, Fighter.GROUND_Y, 0, 0, owner);
        this.tx = foe.x;
        this.foe = foe;
        this.dmg = dmg;
    }

    @Override
    public void update(Fighter target) {
        t++;
        if (t < LAND - 4) {                                     // mengikuti musuh sampai hampir mendarat
            double d = target.x - tx;
            tx += Math.max(-5, Math.min(5, d));
        }
        if (t == LAND) {
            if (Math.abs(target.x - tx) < 100 && target.y > Fighter.GROUND_Y - 70) {
                int dir = target.x >= tx ? 1 : -1;
                if (target.takeHit(dmg * 1.4, dir, 5, 50)) target.stun(50);
            }
        }
        if (t == BOOM) {
            if (Math.abs(target.x - tx) < 190) {
                int dir = target.x >= tx ? 1 : -1;
                target.takeHit(dmg * 1.05, dir, 14, 34);
            }
        }
        if (t > END) alive = false;
    }

    private int frame() {
        if (t < 12) return 0;
        if (t < LAND) return 1;
        if (t < 28) return 2;
        if (t < LAND + 8) return 3;
        if (t < 36) return 4;
        if (t < 42) return 5;
        if (t < 48) return 6;
        if (t < 52) return 7;
        if (t < 58) return 8;
        if (t < 64) return 9;
        if (t < 70) return 10;
        if (t < 76) return 11;
        if (t < 82) return 12;
        if (t < 92) return 13;
        if (t < 106) return 14;
        return 15;
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        double dy = 0;
        if (t < LAND) {
            double k = t / (double) LAND;
            dy = -(1 - k * k) * 420;
            double sw = 40 + 120 * k;                           // bayangan jatuh
            g.setColor(new Color(0, 0, 0, (int) (30 + 70 * k)));
            g.fill(new Ellipse2D.Double(tx - sw / 2, Fighter.GROUND_Y - 4, sw, 14));
        }
        float a = t > END - 16 ? Math.max(0f, (END - t) / 16f) : 1f;
        HdSprites.draw(g, ID, "fx_tent_" + frame(), tx, Fighter.GROUND_Y + 6 + dy, false, S, S, 0, a);
    }
}
