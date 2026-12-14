package entity;

import assets.HdSprites;
import java.awt.Graphics2D;

/** Skill 2 FUF4F4: Hakim muncul lalu memukulkan palu besar ke musuh. */
public class FufHakim extends Projectile {
    private static final String ID = "fuf4f4";
    private static final int HIT = 58, LIFE = 104;
    private final int dir;
    private double hx;
    private final double dmg;
    private int t;
    private final Puffs dust = new Puffs();

    public FufHakim(Fighter owner, Fighter foe, double dmg) {
        super(foe.x, Fighter.GROUND_Y, 0, 0, owner);
        this.dir = foe.x >= owner.x ? 1 : -1;
        this.dmg = dmg;
        this.hx = place(foe.x);
    }

    private double place(double foeX) {
        return Math.max(70, Math.min(Fighter.ARENA_W - 70, foeX + dir * 95));
    }

    @Override
    public void update(Fighter target) {
        t++;
        if (t < 30) hx += Math.max(-4, Math.min(4, place(target.x) - hx));
        double zone = hx - dir * 95;                            // titik jatuh palu
        if (t == HIT) {
            dust.add(zone, Fighter.GROUND_Y, 16, 4, 24, 195);
            if (Math.abs(target.x - zone) < 95 && target.y > Fighter.GROUND_Y - 120) {
                int d = target.x >= hx ? 1 : -1;
                if (target.takeHit(dmg * 1.9, -dir, 9, 55)) target.stun(55);
            }
        }
        if (t == HIT + 8 && Math.abs(target.x - zone) < 150) target.takeHit(8, target.x >= zone ? 1 : -1, 10, 20);
        dust.update();
        if (t > LIFE) alive = false;
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        int fr = Math.min(24, t / 4);
        HdSprites.draw(g, ID, "fx_hakim_" + fr, hx, Fighter.GROUND_Y + 4, dir < 0, 1, 1, 0, 1f);
        dust.draw(g);
    }
}
