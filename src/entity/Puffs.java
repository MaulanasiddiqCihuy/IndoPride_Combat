package entity;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Kumpulan kepulan asap / debu kecil (dipakai skill yang punya efek asap). */
public class Puffs {
    private static final class P {
        double x, y, vx, vy, r;
        int age, life, alpha;
    }

    private final List<P> list = new ArrayList<>();
    private final Random rnd = new Random();

    /**
     * Menambah kepulan di (x, y).
     * @param n      jumlah partikel
     * @param spread kecepatan sebar
     * @param life   umur (frame)
     * @param alpha  kepekatan awal 0..255
     */
    public void add(double x, double y, int n, double spread, int life, int alpha) {
        for (int i = 0; i < n; i++) {
            P p = new P();
            p.x = x + (rnd.nextDouble() - 0.5) * 20;
            p.y = y - rnd.nextDouble() * 10;
            p.vx = (rnd.nextDouble() - 0.5) * 2 * spread;
            p.vy = -rnd.nextDouble() * spread * 0.6;
            p.r = 9 + rnd.nextDouble() * 12;
            p.life = Math.max(4, life + rnd.nextInt(6));
            p.alpha = Math.max(0, Math.min(255, alpha));
            list.add(p);
        }
    }

    public void update() {
        for (Iterator<P> it = list.iterator(); it.hasNext(); ) {
            P p = it.next();
            p.x += p.vx;
            p.y += p.vy;
            p.vx *= 0.94;
            p.vy *= 0.96;
            p.r += 0.5;
            if (++p.age >= p.life) it.remove();
        }
    }

    public boolean isEmpty() {
        return list.isEmpty();
    }

    public void draw(Graphics2D g) {
        for (P p : list) {
            int a = (int) (p.alpha * (1.0 - p.age / (double) p.life));
            if (a <= 0) continue;
            g.setColor(new Color(214, 206, 192, Math.min(255, a)));
            g.fill(new Ellipse2D.Double(p.x - p.r, p.y - p.r, p.r * 2, p.r * 2));
        }
    }
}
