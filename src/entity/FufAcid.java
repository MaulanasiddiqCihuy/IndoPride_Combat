package entity;

import assets.HdSprites;
import java.awt.Graphics2D;

/** Skill 1 FUF4F4: gelombang cairan asam menyapu tanah (damage + racun). */
public class FufAcid extends Projectile {
    private static final String ID = "fuf4f4";
    private static final int FRAMES = 20, LIFE = 110;
    private final int dir;
    private final double startX, len, dmg;
    private int t, poison;
    private boolean hit;

    public FufAcid(Fighter owner, int dir, double dmg) {
        super(owner.x, Fighter.GROUND_Y, 0, 0, owner);
        this.dir = dir;
        this.dmg = dmg;
        this.startX = owner.x + dir * 40;
        this.len = Math.min(dir > 0 ? Fighter.ARENA_W - startX : startX, 520);
    }

    private double front() {
        return startX + dir * len * Math.min(1.0, t / 30.0);
    }

    @Override
    public void update(Fighter target) {
        t++;
        if (t > LIFE) {
            alive = false;
            return;
        }
        double a = Math.min(startX, front()), b = Math.max(startX, front());
        var hb = target.hurtbox();
        boolean over = hb.getMaxX() >= a && hb.getMinX() <= b && target.y >= Fighter.GROUND_Y - 30;
        if (over && !hit) {
            hit = true;
            if (target.takeHit(dmg * 1.5, dir, 6, 22)) poison = 4;
        }
        if (poison > 0 && t % 14 == 0 && over) {              // racun asam menggerogoti
            poison--;
            target.takeHit(2.4, dir, 0.5, 4);
        }
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        double f = front();
        double L = Math.abs(f - startX);
        if (L < 8) return;
        float a = t > LIFE - 25 ? Math.max(0f, (LIFE - t) / 25f) : 1f;
        double seg = 150;
        int n = (int) Math.ceil(L / seg);
        for (int i = 0; i < n; i++) {
            double px = startX + dir * i * seg;
            int fr = (int) ((tick / 2 + i * 3) % FRAMES);
            HdSprites.draw(g, ID, "fx_acid_" + fr, px, Fighter.GROUND_Y + 6, dir < 0, 2.0, 2.2, 0, a);
        }
    }
}
