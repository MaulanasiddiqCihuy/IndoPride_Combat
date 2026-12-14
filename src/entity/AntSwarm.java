package entity;

import assets.GufronSprites;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/** Skill 1 Mamang Gufron: cahaya keluar dari tanah, rombongan semut raksasa merayap lalu mengeroyok musuh. */
public class AntSwarm extends Projectile {
    private static final int EMERGE = 30, ATTACH = 46;
    private final int dir;
    private final double total;
    private int phase, t;

    public AntSwarm(Fighter owner, int dir, double total) {
        super(owner.x + dir * 72, owner.y, dir * 5.5, 0, owner);
        this.dir = dir;
        this.total = total;
    }

    @Override
    public void update(Fighter target) {
        t++;
        switch (phase) {
            case 0:
                if (t >= EMERGE) {
                    phase = 1;
                    t = 0;
                }
                break;
            case 1:
                x += vx;
                if (x < -80 || x > Fighter.ARENA_W + 80) {
                    alive = false;
                    return;
                }
                // ATRIBUSI AI (Claude): kotak serang dipertinggi (46 -> 130 px) dengan bantuan AI agar musuh yang melompat tetap tergigit.
                Rectangle2D.Double box = new Rectangle2D.Double(x - 40, y - 130, 80, 130);   // cukup tinggi: musuh yang baru melompat tetap tergigit
                if (logic.Collision.overlaps(box, target.hurtbox())) {
                    phase = 2;
                    t = 0;
                }
                break;
            case 2:
                x = target.x - dir * 24;
                if (target.isDead()) {
                    phase = 3;
                    t = 0;
                    break;
                }
                if (t % 9 == 1 && t <= 37) target.takeHit(total * 0.14, dir, 1.5, 14);   // gigitan beruntun
                if (t == 40) target.takeHit(total * 0.44, dir, 14, 30);                 // dorongan terakhir
                if (t >= ATTACH) {
                    phase = 3;
                    t = 0;
                }
                break;
            default:
                if (t >= 14) alive = false;
        }
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        boolean flip = dir < 0;
        switch (phase) {
            case 0:     // cahaya keluar dari tanah, semut mulai muncul (frame 0-4 sheet "UNTUK MUSUH")
                GufronSprites.draw(g, "e1_" + Math.min(4, t * 5 / EMERGE), x, y, flip, 1.0, 1f);
                break;
            case 1:     // rombongan semut merayap
                GufronSprites.draw(g, "e1_" + (5 + (int) (tick / 5 % 2)), x, y, flip, 1.0, 1f);
                break;
            case 2: {   // mengeroyok musuh
                double sh = (tick % 4 < 2) ? 1.5 : -1.5;
                GufronSprites.draw(g, "e1_" + (5 + (int) (tick / 4 % 2)), x + dir * 18, y + sh, flip, 1.15, 1f);
                if (t % 9 < 4 || t >= 38) {
                    double r = t >= 38 ? 46 : 26;
                    g.setColor(new Color(255, 220, 70, 230));
                    star(g, x + dir * 40, y - 34, r, r * 0.45);
                    g.setColor(new Color(255, 255, 255, 240));
                    star(g, x + dir * 40, y - 34, r * 0.55, r * 0.25);
                }
                break;
            }
            default:
                GufronSprites.draw(g, "e1_5", x, y, flip, 1.0, Math.max(0f, 1f - t / 14f));
        }
    }

    private void star(Graphics2D g, double cx, double cy, double r1, double r2) {
        Path2D.Double p = new Path2D.Double();
        int n = 8;
        for (int i = 0; i < n * 2; i++) {
            double a = Math.PI * i / n;
            double r = (i % 2 == 0) ? r1 : r2;
            double px = cx + Math.cos(a) * r, py = cy + Math.sin(a) * r;
            if (i == 0) p.moveTo(px, py);
            else p.lineTo(px, py);
        }
        p.closePath();
        g.fill(p);
    }
}
