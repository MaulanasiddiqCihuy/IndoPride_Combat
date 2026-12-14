package entity;

import assets.GufronSprites;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/** Skill 3 Mamang Gufron: babi hutan muncul dari asap lalu berlari dan menubruk musuh. */
public class BoarCharge extends Projectile {
    private static final double SPEED = 13.5;
    private final int dir;
    private final double dmg;
    private final Puffs dust = new Puffs();
    private int t, hitT = -1;

    public BoarCharge(Fighter owner, double sx, int dir, double dmg) {
        super(sx, owner.y, dir * SPEED, 0, owner);
        this.dir = dir;
        this.dmg = dmg;
        dust.add(sx, owner.y, 6, 3, 20, 190);
    }

    @Override
    public void update(Fighter target) {
        t++;
        dust.update();
        if (hitT >= 0) {                              // sudah menubruk: babi lenyap dalam kepulan debu
            hitT++;
            if (hitT >= 14 && dust.isEmpty()) alive = false;
            if (hitT > 40) alive = false;
            return;
        }
        x += vx;
        if (t % 3 == 0) dust.add(x - dir * 50, y, 1, 1.4, 14, 170);
        if (x < -120 || x > Fighter.ARENA_W + 120) {
            alive = false;
            return;
        }
        Rectangle2D.Double box = new Rectangle2D.Double(x - 62, y - 76, 124, 76);
        if (logic.Collision.overlaps(box, target.hurtbox())) {
            if (target.takeHit(dmg, dir, 18, 34)) target.stun(10);
            hitT = 0;
            dust.add(target.x, y, 10, 4, 24, 205);
        }
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        dust.draw(g);
        float a = hitT >= 0 ? Math.max(0f, 1f - hitT / 12f) : Math.min(1f, t / 6f);
        if (a <= 0f) return;
        GufronSprites.draw(g, "boar_" + (int) (tick / 3 % 6), x, y + 4, dir < 0, 1.0, a);
    }
}
