package entity;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.Random;

/** Efek tanda + hijau naik saat Mulyono makan (menambah darah). */
public class HealFx extends Projectile {
    private int t;
    private final Fighter who;
    private final double[][] pts = new double[9][3];

    public HealFx(Fighter who) {
        super(who.x, who.y, 0, 0, who);
        this.who = who;
        Random r = new Random();
        for (double[] p : pts) {
            p[0] = (r.nextDouble() - 0.5) * 70;
            p[1] = -10 - r.nextDouble() * 50;
            p[2] = 0.9 + r.nextDouble() * 1.2;
        }
    }

    @Override
    public void update(Fighter target) {
        if (++t > 56) alive = false;
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        float a = Math.max(0f, 1f - t / 56f);
        g.setStroke(new BasicStroke(3f));
        for (double[] p : pts) {
            double px = who.x + p[0], py = who.y + p[1] - t * p[2];
            g.setColor(new Color(90, 255, 130, (int) (230 * a)));
            g.drawLine((int) px - 5, (int) py, (int) px + 5, (int) py);
            g.drawLine((int) px, (int) py - 5, (int) px, (int) py + 5);
        }
        g.setFont(g.getFont().deriveFont(Font.BOLD, 20f));
        g.setColor(new Color(0, 60, 20, (int) (200 * a)));
        g.drawString("+10", (int) who.x - 13, (int) (who.y - 118 - t * 0.7) + 2);
        g.setColor(new Color(120, 255, 150, (int) (255 * a)));
        g.drawString("+10", (int) who.x - 14, (int) (who.y - 120 - t * 0.7));
    }
}
