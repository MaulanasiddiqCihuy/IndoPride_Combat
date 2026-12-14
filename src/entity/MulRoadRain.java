package entity;

import assets.HdSprites;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** Skill 1 Mulyono: black hole di atas musuh menjatuhkan 4 potongan jalan tol (kanan, kiri, tengah, lalu tepat di musuh). */
public class MulRoadRain extends Projectile {
    private static final String ID = "mulyono";
    private static final int[] LAND = {72, 90, 108, 126};
    private static final int FALL = 20, END = 250;
    private final Fighter foe;
    private final double x0;
    private final double[] sx = new double[4], tilt = {0.05, -0.04, 0.03, -0.02};
    private final boolean[] landed = new boolean[4];
    private int t;
    private final Puffs puffs = new Puffs();

    public MulRoadRain(Fighter owner, Fighter foe) {
        super(foe.x, Fighter.GROUND_Y, 0, 0, owner);
        this.foe = foe;
        this.x0 = Math.max(150, Math.min(Fighter.ARENA_W - 150, foe.x));
    }

    private double holeX() {
        return x0;
    }

    @Override
    public void update(Fighter target) {
        t++;
        double dir = owner.x <= x0 ? 1 : -1;
        sx[0] = x0 + 150;
        sx[1] = x0 - 150;
        sx[2] = x0 + 55 * dir;
        if (t < LAND[3] - 24) sx[3] = target.x;                // potongan terakhir membidik musuh
        for (int i = 0; i < 4; i++) {
            if (!landed[i] && t >= LAND[i]) {
                landed[i] = true;
                puffs.add(sx[i], Fighter.GROUND_Y, 14, 2.4, i == 3 ? 26 : 20, 190);
                double dx = Math.abs(target.x - sx[i]);
                int d = target.x >= sx[i] ? 1 : -1;
                if (i == 3) {
                    if (dx < 120 && target.y > Fighter.GROUND_Y - 110) {
                        if (target.takeHit(34, d, 8, 70)) target.stun(70);
                    }
                } else if (dx < 90 && target.y > Fighter.GROUND_Y - 60) {
                    target.takeHit(6, d, 6, 14);
                }
            }
        }
        puffs.update();
        if (t > END) alive = false;
    }

    private int holeSprite() {
        if (t < 10) return 0;
        if (t < 22) return 1;
        if (t < 36) return 3;
        if (t < 150) return (t / 6) % 2 == 0 ? 5 : 7;
        if (t < 166) return 9;
        return 10;
    }

    private double holeScale() {
        int h = holeSprite();
        return h == 0 ? 1.4 : h == 1 ? 1.9 : h == 3 ? 2.4 : h == 9 ? 2.6 : h == 10 ? 1.8 : 3.0;
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        float fade = t > END - 20 ? Math.max(0f, (END - t) / 20f) : 1f;
        if (t < 176) {
            double hy = 74;
            float a = t < 6 ? t / 6f : 1f;
            double r = 110 * holeScale() / 3.0 * 2.4;
            if (t > 20 && t < 160) {                            // aura gelap di sekitar pusaran
                g.setPaint(new RadialGradientPaint((float) holeX(), (float) hy, (float) r, new float[]{0f, 1f},
                        new Color[]{new Color(40, 0, 70, 90), new Color(40, 0, 70, 0)}));
                g.fill(new Ellipse2D.Double(holeX() - r, hy - r * 0.6, r * 2, r * 1.2));
            }
            HdSprites.draw(g, ID, "fx_hole_" + holeSprite(), holeX(), hy, false, holeScale(), holeScale() * 0.55, 0, a);
        }
        for (int i = 0; i < 4; i++) {
            if (t < LAND[i] - FALL) continue;
            double k = Math.min(1.0, (t - (LAND[i] - FALL)) / (double) FALL);
            double sxp = sx[i];
            double y = 80 + (Fighter.GROUND_Y + 6 - 80) * k * k;
            double rot = tilt[i] + (1 - k) * (i % 2 == 0 ? -0.55 : 0.55);
            double sc = 0.55 + 0.5 * Math.min(1.0, k * 1.4);
            HdSprites.draw(g, ID, "fx_road", sxp, y, false, 0.85 * sc, 0.5 * sc, rot, fade);
            if (k >= 1.0 && t - LAND[i] < 8) {                  // kilatan putih saat menghantam tanah
                double r = 30 + (t - LAND[i]) * 9;
                g.setColor(new Color(255, 255, 255, (int) (220 * (1 - (t - LAND[i]) / 8.0))));
                Path2D.Double st = new Path2D.Double();
                for (int j = 0; j < 16; j++) {
                    double ang = j * Math.PI / 8, rr = j % 2 == 0 ? r : r * 0.4;
                    double px = sxp + Math.cos(ang) * rr, py = Fighter.GROUND_Y - 6 + Math.sin(ang) * rr * 0.55;
                    if (j == 0) st.moveTo(px, py);
                    else st.lineTo(px, py);
                }
                st.closePath();
                g.fill(st);
            }
        }
        puffs.draw(g);
    }
}
