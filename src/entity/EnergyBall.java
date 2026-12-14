package entity;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import logic.Collision;

/**
 * Bola energi dari Skill 1 (perilaku proyektil bawaan).
 *
 * <p>ATRIBUSI AI (Claude): isi kelas dipindah dari Projectile lama; pengecekan tabrakan kini memakai
 * {@link Collision} supaya logika tabrakan terpisah dari kode gambar.</p>
 */
public class EnergyBall extends Projectile {

    public EnergyBall(double x, double y, double vx, double damage, Fighter owner) {
        super(x, y, vx, damage, owner);
    }

    @Override
    public void update(Fighter target) {
        x += vx;
        if (x < -40 || x > Fighter.ARENA_W + 40) {
            alive = false;
            return;
        }
        if (Collision.overlaps(bounds(), target.hurtbox())) {
            target.takeHit(damage, vx > 0 ? 1 : -1, 7, 16);
            alive = false;
        }
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        Color c = owner.data.color;
        int dir = vx > 0 ? -1 : 1;
        for (int i = 1; i <= 4; i++) {   // ekor
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 90 - i * 18));
            double r = 13 - i * 2;
            g.fill(new Ellipse2D.Double(x + dir * i * 9 - r, y - r, r * 2, r * 2));
        }
        double pulse = 3 * Math.sin(tick * 0.5);
        g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 70));
        g.fill(new Ellipse2D.Double(x - 22 - pulse, y - 22 - pulse, 44 + pulse * 2, 44 + pulse * 2));
        g.setColor(c);
        g.fill(new Ellipse2D.Double(x - 13, y - 13, 26, 26));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(x - 6, y - 6, 12, 12));
    }
}
