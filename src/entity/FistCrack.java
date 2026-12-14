package entity;

import assets.HdSprites;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.util.Random;

/** Retakan tanah dari Hantaman DR T1RT4. Musuh di tanah yang terkena retakan -> STUN. */
public class FistCrack extends Projectile {
    private static final String ID = "dr_t1rt4";
    private final int dir;
    private final boolean giant;
    private final double startX, length;
    private int t;
    private boolean hit;
    private final Random rnd = new Random();

    public FistCrack(Fighter owner, int dir, boolean giant) {
        super(owner.x, Fighter.GROUND_Y, 0, 0, owner);
        this.dir = dir;
        this.giant = giant;
        this.length = giant ? 560 : 300;
        this.startX = owner.x + dir * (giant ? 150 : 62);
    }

    private double front() {
        double k = Math.min(1.0, t / 14.0);
        return startX + dir * length * (1 - (1 - k) * (1 - k));
    }

    @Override
    public void update(Fighter target) {
        t++;
        if (t > 44) {
            alive = false;
            return;
        }
        if (!hit && t <= 22 && target.y >= Fighter.GROUND_Y - 12) {
            double a = Math.min(startX, front()), b = Math.max(startX, front());
            var hb = target.hurtbox();
            if (hb.getMaxX() >= a && hb.getMinX() <= b) {
                hit = true;
                if (target.takeHit(giant ? 14 : 8, dir, 4, 10)) {
                    if (giant) target.launch();               // fase 3: terbang ke atas
                    else target.stun(80);
                }
            }
        }
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        double fr = front();
        double len = Math.abs(fr - startX);
        if (len < 4) return;
        int k = t < 7 ? 1 : t < 18 ? 2 : 3;
        String nm = "fx_crack_" + k;
        double w = HdSprites.width(ID, nm);
        float a = t > 32 ? Math.max(0f, 1f - (t - 32) / 12f) : 1f;
        double sx = len / Math.max(1, w);
        double sy = giant ? 1.9 : 1.5;
        HdSprites.draw(g, ID, nm, startX, Fighter.GROUND_Y + 8, dir < 0, sx, sy, 0, a);
        // debu & serpihan batu di ujung retakan
        if (t < 26) {
            for (int i = 0; i < 4; i++) {
                double px = fr - dir * rnd.nextInt(60) + rnd.nextInt(16) - 8;
                double r = 5 + rnd.nextInt(giant ? 14 : 8);
                g.setColor(new Color(160, 140, 112, 130));
                g.fill(new Ellipse2D.Double(px - r, Fighter.GROUND_Y - r - rnd.nextInt(14), r * 2, r * 2));
            }
        }
    }
}
