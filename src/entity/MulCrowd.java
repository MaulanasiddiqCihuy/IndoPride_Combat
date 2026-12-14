package entity;

import assets.HdSprites;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/** Skill 3 Mulyono: rombongan penduduk (berlapis-lapis) berlari menabrak musuh. */
public class MulCrowd extends Projectile {
    private static final String ID = "mulyono";
    private static final double[] SCALE = {0.9, 1.0, 0.85, 1.0, 0.9, 1.0, 1.0, 0.95};
    private final int dir;
    private final List<double[]> crowd = new ArrayList<>();   // x, y, speed, type, phase, row, crossed
    private int t, hits;
    private boolean bigHit;
    private final Puffs dust = new Puffs();

    public MulCrowd(Fighter owner, Fighter foe) {
        super(owner.x, Fighter.GROUND_Y, 0, 0, owner);
        this.dir = foe.x >= owner.x ? 1 : -1;
        Random r = new Random();
        for (int i = 0; i < 56; i++) {
            int row = r.nextInt(5);
            double back = 30 + r.nextDouble() * 420;
            crowd.add(new double[]{owner.x - dir * back, Fighter.GROUND_Y + (row - 3) * 7, 7.5 + r.nextDouble() * 3.5,
                    r.nextInt(8), r.nextInt(8), row, 0});
        }
    }

    @Override
    public void update(Fighter target) {
        t++;
        int alive = 0;
        for (double[] m : crowd) {
            double before = m[0];
            m[0] += dir * m[2];
            if (m[0] > -120 && m[0] < Fighter.ARENA_W + 120) alive++;
            boolean crossed = (before - target.x) * (m[0] - target.x) <= 0;
            if (crossed && m[6] == 0) {
                m[6] = 1;
                if (target.y > Fighter.GROUND_Y - 80 && target.state != Fighter.State.DEFEAT) {
                    if (!bigHit) {
                        bigHit = true;
                        if (target.takeHit(28, dir, 14, 40)) target.stun(40);
                    } else if (hits < 18) {
                        hits++;
                        target.takeHit(1.4, dir, 4, 6);
                    }
                    dust.add(target.x, Fighter.GROUND_Y, 4, 2, 14, 200);
                }
            }
        }
        dust.update();
        if (alive == 0 && dust.isEmpty() || t > 260) this.alive = false;
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        List<double[]> order = new ArrayList<>(crowd);
        order.sort(Comparator.comparingDouble(m -> m[1]));
        for (double[] m : order) {
            if (m[0] < -100 || m[0] > Fighter.ARENA_W + 100) continue;
            int type = (int) m[3];
            int fr = (int) ((tick / 3 + (long) m[4]) % 8);
            double sc = SCALE[type] * (0.82 + m[5] * 0.07);
            HdSprites.draw(g, ID, "res" + type + "_" + fr, m[0], m[1], dir < 0, sc, sc, 0, 1f);
        }
        dust.draw(g);
    }
}
