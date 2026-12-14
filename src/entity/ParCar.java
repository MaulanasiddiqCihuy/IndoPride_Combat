package entity;

import assets.HdSprites;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;

/** Skill 3 PARORO: tanda seru merah di atas musuh, lalu mobil MBG menabrak (damage besar). */
public class ParCar extends Projectile {
    private static final String ID = "paroro";
    private static final int WARN = 58;
    private final int dir;                  // arah gerak mobil
    private final double dmg;
    private double cx, lockX;
    private int t;
    private boolean hit;
    private double signY;
    private final Puffs dust = new Puffs();
    private final double k, carH, carW;     // pengali ukuran gambar, tinggi dan lebar mobil

    public ParCar(Fighter owner, Fighter foe, double dmg) {
        super(owner.x, Fighter.GROUND_Y, 0, 0, owner);
        this.dir = owner.x <= foe.x ? -1 : 1;                 // mobil datang dari sisi seberang pemilik
        this.dmg = dmg;
        this.cx = dir < 0 ? Fighter.ARENA_W + 200 : -200;
        this.lockX = foe.x;
        this.carH = SkillTuning.CAR_HEIGHT * owner.data.bodyH * Fighter.VK;
        this.k = HdSprites.fitFactor(ID, "fx_car", carH);
        this.carW = HdSprites.visibleWidth(ID, "fx_car", k);
    }

    @Override
    public void update(Fighter target) {
        t++;
        if (t < WARN - 16) lockX = target.x;
        signY = target.y - target.data.bodyH * Fighter.VK - 46;
        if (t >= WARN) {
            cx += dir * 25;
            if (t % 2 == 0) dust.add(cx - dir * carW * 0.4, Fighter.GROUND_Y, 1, 2, 12, 190);
            if (!hit) {
                Rectangle2D.Double box = new Rectangle2D.Double(cx - carW * 0.46, Fighter.GROUND_Y - carH, carW * 0.92, carH);
                if (logic.Collision.overlaps(box, target.hurtbox())) {
                    hit = true;
                    if (target.takeHit(dmg * 2.6, dir, 18, 70)) {
                        target.vy = -8;
                        target.stun(60);
                    }
                    dust.add(target.x, Fighter.GROUND_Y, 8, 4, 22, 200);
                }
            }
            if ((dir < 0 && cx < -260) || (dir > 0 && cx > Fighter.ARENA_W + 260)) alive = false;
        }
        dust.update();
        if (t > 260) alive = false;
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        if (t < WARN + 6) {                                       // tanda seru merah berkedip
            double bob = Math.sin(tick * 0.5) * 4;
            double sx = lockX, sy = signY + bob;
            g.setColor(new Color(0, 0, 0, 120));
            g.fill(new Ellipse2D.Double(sx - 20, sy - 20 + 3, 40, 40));
            g.setColor(new Color(235, 30, 30));
            g.fill(new Ellipse2D.Double(sx - 20, sy - 20, 40, 40));
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 34));
            g.drawString("!", (int) sx - 6, (int) sy + 12);
        }
        if (t >= WARN - 4) HdSprites.drawGrounded(g, ID, "fx_car", cx + SkillTuning.CAR_DX, Fighter.GROUND_Y + SkillTuning.CAR_DY,
                dir > 0, k, 0, 1f);
        dust.draw(g);
    }
}
