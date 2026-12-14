package entity;

import assets.HdSprites;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/** Skill 3 FUF4F4: 5 pengejar di kiri dan 5 di kanan musuh, semuanya berlari menabrak musuh. */
public class FufChasers extends Projectile {
    private static final String ID = "fuf4f4";
    private final List<double[]> men = new ArrayList<>();   // x, y, delay, passed, speed, row, facing
    private int t;
    private final Puffs dust = new Puffs();

    public FufChasers(Fighter owner, Fighter foe) {
        super(foe.x, Fighter.GROUND_Y, 0, 0, owner);
        Random r = new Random();
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 5; i++) {
                double x = foe.x + side * (200 + i * 52);
                x = Math.max(-20, Math.min(Fighter.ARENA_W + 20, x));
                men.add(new double[]{x, Fighter.GROUND_Y + (i % 3 - 1) * 8, i * 5 + (side > 0 ? 2 : 0), 0, 8 + r.nextDouble() * 2, i % 3, side > 0 ? -1 : 1});
            }
        }
    }

    @Override
    public void update(Fighter target) {
        t++;
        for (double[] m : men) {
            if (t < m[2]) continue;
            if (m[3] == 0) {                                      // masih mengejar musuh
                double d = target.x - m[0];
                m[6] = d >= 0 ? 1 : -1;
                m[0] += m[6] * m[4];
                if (Math.abs(d) < 34) {
                    m[3] = m[6];                                  // tabrakan: lanjut berlari menembus
                    if (target.y > Fighter.GROUND_Y - 90) {
                        if (target.takeHit(4.5, (int) m[6], 4, 8)) target.stun(8);
                        dust.add(target.x, Fighter.GROUND_Y, 3, 2, 12, 200);
                    }
                }
            } else {
                m[0] += m[3] * m[4];
            }
        }
        dust.update();
        boolean any = false;
        for (double[] m : men) if (m[0] > -80 && m[0] < Fighter.ARENA_W + 80) any = true;
        if (!any && dust.isEmpty() || t > 240) alive = false;
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        List<double[]> order = new ArrayList<>(men);
        order.sort(Comparator.comparingDouble(m -> m[1]));
        for (double[] m : order) {
            if (t < m[2]) continue;
            double since = t - m[2];
            float a = since < 8 ? (float) since / 8f : 1f;
            int fr = (int) ((tick / 3 + (long) m[2]) % 8);
            HdSprites.draw(g, ID, "fx_chase_" + fr, m[0], m[1], m[6] < 0, 1, 1, 0, a);
        }
        dust.draw(g);
    }
}
