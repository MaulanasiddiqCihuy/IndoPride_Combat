package entity;

import assets.HdSprites;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Skill 3 KANG DM: awan muncul di atas musuh lalu menjatuhkan cangcut sampai menumpuk. */
public class KdUnderwear extends Projectile {
    private static final String ID = "kang_dm";
    private static final int RAIN_START = 36, RAIN_END = 150, FINAL = 160, END = 236;
    private static final double CLOUD_DY = 270, S = 3.0;
    private double cx;
    private int t;
    private final Random rnd = new Random();
    private final List<double[]> drops = new ArrayList<>();   // x, y, vy, rot, vrot, idx
    private final List<double[]> pile = new ArrayList<>();    // x, yOffset, rot, idx

    public KdUnderwear(Fighter owner, Fighter foe) {
        super(owner.x, Fighter.GROUND_Y, 0, 0, owner);
        cx = foe.x;
    }

    @Override
    public void update(Fighter target) {
        t++;
        cx += Math.max(-1.4, Math.min(1.4, target.x - cx));
        int dir = target.x >= cx ? 1 : -1;
        if (t >= RAIN_START && t < RAIN_END) {
            for (int i = 0; i < 1; i++) {
                drops.add(new double[]{cx + rnd.nextInt(240) - 120, Fighter.GROUND_Y - CLOUD_DY + 40,
                        4.5 + rnd.nextDouble() * 3, rnd.nextDouble() * 6.28, rnd.nextDouble() * 0.3 - 0.15, rnd.nextInt(16)});
            }
            if ((t - RAIN_START) % 8 == 0 && Math.abs(target.x - cx) < 100) {
                target.takeHit(2.2, dir, 1, 5);
            }
        }
        for (int i = drops.size() - 1; i >= 0; i--) {
            double[] d = drops.get(i);
            d[1] += d[2];
            d[3] += d[4];
            if (d[1] >= Fighter.GROUND_Y - rnd.nextInt(16)) {
                if (pile.size() < 90) {
                    double h = Math.min(1.0, (t - RAIN_START) / 110.0);
                    pile.add(new double[]{cx + (rnd.nextDouble() - 0.5) * 120 * (1.15 - 0.5 * h), -rnd.nextDouble() * 40 * h, d[3], d[5]});
                }
                drops.remove(i);
            }
        }
        if (t == FINAL && Math.abs(target.x - cx) < 130) {
            if (target.takeHit(14, dir, 6, 45)) target.stun(36);
        }
        if (t > END) alive = false;
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        float fade = t > END - 20 ? Math.max(0f, (END - t) / 20f) : 1f;
        // awan: tumbuh dari kecil lalu bergoyang
        int cf = t < 4 ? 1 : Math.min(7, 1 + t / 5);
        double wob = Math.sin(tick * 0.08) * 4;
        float ca = (t > RAIN_END + 20) ? Math.max(0f, 1f - (t - RAIN_END - 20) / 30f) : 1f;
        HdSprites.draw(g, ID, "fx_cloud_" + cf, cx + wob, Fighter.GROUND_Y - CLOUD_DY, false, S, S, 0, Math.min(1f, t / 8f) * ca * fade);
        // tumpukan di tanah
        for (double[] p : pile) {
            HdSprites.draw(g, ID, "fx_pants_" + (int) p[3], p[0], Fighter.GROUND_Y + 4 + p[1], false, 1.7, 1.7, p[2], fade);
        }
        if (t >= FINAL - 6) {                                         // tumpukan besar
            double k = Math.min(1.0, (t - (FINAL - 6)) / 10.0);
            for (int i = 0; i < 4; i++) {
                double px = cx + (i - 1.5) * 52;
                double py = Fighter.GROUND_Y + 2 - (i % 2) * 14 - (1 - k) * 160;
                HdSprites.draw(g, ID, "fx_pants_" + (16 + i), px, py, false, 1.1, 1.1, (i - 1.5) * 0.12, (float) k * fade);
            }
        }
        for (double[] d : drops) {
            HdSprites.draw(g, ID, "fx_pants_" + (int) d[5], d[0], d[1], false, 1.5, 1.5, d[3], fade);
        }
        if (t >= RAIN_START && t < RAIN_END) {                         // tetes hujan kecil
            g.setColor(new Color(190, 205, 230, 120));
            for (int i = 0; i < 6; i++) {
                int rx = (int) (cx + rnd.nextInt(220) - 110);
                int ry = (int) (Fighter.GROUND_Y - CLOUD_DY + 50 + rnd.nextInt(240));
                g.drawLine(rx, ry, rx - 2, ry + 10);
            }
        }
    }
}
