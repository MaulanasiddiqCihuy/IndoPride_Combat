package entity;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;

/**
 * Efek skill serba guna untuk Paroro, Fuf4f4, Mulyono dan Megachan (versi gambar bentuk dasar).
 * Satu kelas, banyak jenis (Kind). Gambar sprite khusus bisa ditambahkan nanti tanpa mengubah logika skill.
 */
public class SkillFx extends Projectile {
    public enum Kind { PALM, WAVE, TEXT, VAN, ACID, GAVEL, CHASER, SLAB, ISLAND, RUNNER }

    private final Kind kind;
    private final Color col;
    private final String label;
    private final double w, h, knock;
    private final int stunF, slowF, dotF, delay;
    private final double dotPer;
    private int t, life, dotLeft;
    private boolean hit, dropped, boomed;
    private double fy, fvy, tx, startY;
    private Fighter victim;
    private final int dir;

    private SkillFx(Kind kind, Fighter owner, double x, double y, double vx, double damage, int dir, int life,
                    double w, double h, double knock, int stunF, int slowF, int dotF, double dotPer,
                    int delay, Color col, String label) {
        super(x, y, vx, damage, owner);
        this.kind = kind;
        this.dir = dir;
        this.life = life;
        this.w = w;
        this.h = h;
        this.knock = knock;
        this.stunF = stunF;
        this.slowF = slowF;
        this.dotF = dotF;
        this.dotPer = dotPer;
        this.delay = delay;
        this.col = col;
        this.label = label;
        this.startY = y;
    }

    // ---------------------------------------------------------------- pembuat
    /** Paroro skill 1: pohon sawit; buahnya jatuh saat musuh mendekat dan meledak bila kena. */
    public static SkillFx palm(Fighter o, double x, int dir, double dmg) {
        return new SkillFx(Kind.PALM, o, x, Fighter.GROUND_Y, 0, dmg, dir, 420, 150, 40, 12, 18, 0, 0, 0, 0,
                new Color(60, 150, 60), null);
    }

    /** Paroro skill 2: gelombang suara (terpental + damage). */
    public static SkillFx scream(Fighter o, int dir, double dmg) {
        return new SkillFx(Kind.WAVE, o, o.x + dir * 40, Fighter.GROUND_Y - 55, dir * 12, dmg, dir, 60, 54, 120, 22, 20, 0, 0, 0, 0,
                new Color(255, 230, 120), null);
    }

    /** Paroro skill 3: tanda seru merah lalu mobil MBG menabrak musuh. */
    public static SkillFx van(Fighter o, double targetX, int dir, double dmg) {
        SkillFx s = new SkillFx(Kind.VAN, o, targetX - dir * 760, Fighter.GROUND_Y, dir * 27, dmg, dir, 140, 150, 80, 24, 34, 0, 0, 0, 48,
                new Color(235, 235, 245), null);
        s.tx = targetX;
        return s;
    }

    /** Fuf4f4 skill 1: gelombang cairan asam + racun. */
    public static SkillFx acid(Fighter o, int dir, double dmg) {
        return new SkillFx(Kind.ACID, o, o.x + dir * 40, Fighter.GROUND_Y - 22, dir * 7, dmg, dir, 80, 90, 44, 8, 0, 0, 150, 0.09, 0,
                new Color(120, 230, 60), null);
    }

    /** Fuf4f4 skill 2: lingkaran sihir -> Hakim memukulkan palu (damage + stun). */
    public static SkillFx gavel(Fighter o, double targetX, double dmg) {
        SkillFx s = new SkillFx(Kind.GAVEL, o, targetX, Fighter.GROUND_Y, 0, dmg, 1, 96, 90, 120, 10, 70, 0, 0, 0, 60,
                new Color(190, 120, 255), null);
        s.tx = targetX;
        return s;
    }

    /** Fuf4f4 skill 3: pengejar kecil yang berlari ke arah musuh. */
    public static SkillFx chaser(Fighter o, double sx, double dmg) {
        return new SkillFx(Kind.CHASER, o, sx, Fighter.GROUND_Y, 0, dmg, 1, 150, 30, 60, 9, 12, 0, 0, 0, 0,
                new Color(255, 120, 90), null);
    }

    /** Mulyono skill 1: potongan jalan tol jatuh dari atas musuh. */
    public static SkillFx slab(Fighter o, double x, int delay, double dmg) {
        return new SkillFx(Kind.SLAB, o, x, -120, 0, dmg, 1, 150 + delay, 120, 40, 6, 14, 0, 0, 0, delay,
                new Color(110, 112, 128), null);
    }

    /** Mulyono skill 3: penduduk berlari menabrak musuh. */
    public static SkillFx runner(Fighter o, double sx, int dir, double dmg) {
        return new SkillFx(Kind.RUNNER, o, sx, Fighter.GROUND_Y, dir * 9, dmg, dir, 140, 34, 64, 12, 10, 0, 0, 0, 0,
                new Color(240, 190, 120), null);
    }

    /** Megachan skill 2: pulau melayang membesar lalu jatuh (damage + stun). */
    public static SkillFx island(Fighter o, double targetX, double dmg) {
        SkillFx s = new SkillFx(Kind.ISLAND, o, targetX, -200, 0, dmg, 1, 150, 190, 70, 8, 60, 0, 0, 0, 56,
                new Color(120, 170, 80), null);
        s.tx = targetX;
        return s;
    }

    /** Megachan skill 3: teks laser (damage + musuh melambat). */
    public static SkillFx textLaser(Fighter o, int dir, double dmg, String text) {
        return new SkillFx(Kind.TEXT, o, o.x + dir * 50, Fighter.GROUND_Y - 70, dir * 15, dmg, dir, 90, 380, 44, 12, 14, 240, 0, 0, 0,
                new Color(255, 70, 60), text);
    }

    // ---------------------------------------------------------------- logika
    @Override
    public void update(Fighter target) {
        t++;
        if (dotLeft > 0 && victim != null) {          // racun
            victim.chip(dotPer);
            if (--dotLeft == 0) alive = false;
            return;
        }
        if (--life <= 0) {
            alive = false;
            return;
        }
        switch (kind) {
            case PALM: updatePalm(target); break;
            case VAN:
                if (t > delay) {
                    x += vx;
                    hitBox(target, x - w / 2, y - h, w, h);
                }
                break;
            case GAVEL:
                if (t == delay && Math.abs(target.x - tx) < 100) {
                    land(target);
                }
                break;
            case SLAB:
            case ISLAND:
                if (t > delay && !hit) {
                    fvy += 1.1;
                    y += fvy;
                    double ground = Fighter.GROUND_Y;
                    if (y >= ground) {
                        y = ground;
                        hit = true;
                        if (Math.abs(target.x - x) < w / 2 + 16) land(target);
                    } else if (y > ground - 120) {
                        Rectangle2D.Double b = new Rectangle2D.Double(x - w / 2, y - h, w, h);
                        if (logic.Collision.overlaps(b, target.hurtbox())) {
                            hit = true;
                            land(target);
                        }
                    }
                } else if (hit && t > delay + 60) {
                    alive = false;
                }
                break;
            case CHASER: {
                double d = target.x - x;
                x += Math.signum(d) * 7.5;
                hitBox(target, x - w / 2, y - h, w, h);
                break;
            }
            default:                                   // WAVE, TEXT, ACID, RUNNER
                x += vx;
                if (x < -w - 60 || x > Fighter.ARENA_W + w + 60) {
                    alive = false;
                    return;
                }
                hitBox(target, kind == Kind.TEXT ? x - (dir > 0 ? w : 0) : x - w / 2, y - h / 2, w, h);
        }
    }

    private void updatePalm(Fighter target) {
        if (!dropped) {
            if (Math.abs(target.x - x) < 200 && t > 20) {
                dropped = true;
                fy = Fighter.GROUND_Y - 190;
                fvy = 0;
            }
            return;
        }
        if (boomed) {
            if (--life > 18) life = 18;
            return;
        }
        fvy += 0.9;
        fy += fvy;
        Rectangle2D.Double b = new Rectangle2D.Double(x - 20, fy - 20, 40, 40);
        if (logic.Collision.overlaps(b, target.hurtbox())) {
            boomed = true;
            land(target);
        } else if (fy >= Fighter.GROUND_Y - 14) {
            boomed = true;
        }
    }

    private void hitBox(Fighter target, double bx, double by, double bw, double bh) {
        if (hit) return;
        if (logic.Collision.overlaps(new Rectangle2D.Double(bx, by, bw, bh), target.hurtbox())) land(target);
    }

    private void land(Fighter target) {
        hit = true;
        int d = kind == Kind.PALM ? (target.x >= x ? 1 : -1) : (dir == 0 ? 1 : dir);
        boolean hurt = target.takeHit(damage, d, knock, stunF);
        if (hurt) {
            if (stunF >= 30) target.stun(stunF);
            if (slowF > 0) target.slowTime = Math.max(target.slowTime, slowF);
            if (dotF > 0) {
                victim = target;
                dotLeft = dotF;
                return;
            }
        }
        if (kind == Kind.WAVE || kind == Kind.TEXT || kind == Kind.CHASER || kind == Kind.RUNNER || kind == Kind.ACID
                || kind == Kind.VAN) alive = false;
    }

    // ---------------------------------------------------------------- gambar
    @Override
    public void draw(Graphics2D g, long tick) {
        switch (kind) {
            case PALM: drawPalm(g); break;
            case WAVE:
                g.setStroke(new BasicStroke(5));
                for (int i = 0; i < 3; i++) {
                    g.setColor(new Color(255, 235, 140, 200 - i * 55));
                    double r = 30 + i * 18;
                    g.draw(new Ellipse2D.Double(x - r * 0.5 - dir * i * 16, y - r, r, r * 2));
                }
                break;
            case TEXT: {
                g.setFont(new Font("Arial Black", Font.BOLD, 20));
                FontMetrics fm = g.getFontMetrics();
                String s = label == null ? "" : label;
                int sw = fm.stringWidth(s);
                int tx0 = dir > 0 ? (int) x - sw : (int) x;
                g.setColor(new Color(0, 0, 0, 170));
                g.drawString(s, tx0 + 2, (int) y + 8);
                g.setColor(col);
                g.drawString(s, tx0, (int) y + 6);
                break;
            }
            case VAN: drawVan(g); break;
            case ACID:
                g.setColor(new Color(110, 220, 50, 170));
                g.fill(new Ellipse2D.Double(x - w / 2, y - h / 2, w, h));
                g.setColor(new Color(200, 255, 120, 200));
                g.fill(new Ellipse2D.Double(x - w / 4, y - h / 3, w / 2, h / 2));
                break;
            case GAVEL: drawGavel(g); break;
            case CHASER:
            case RUNNER:
                g.setColor(col);
                g.fill(new Ellipse2D.Double(x - 9, y - h, 18, 18));
                g.setStroke(new BasicStroke(4));
                g.drawLine((int) x, (int) (y - h + 18), (int) x, (int) (y - 22));
                double sw2 = Math.sin(t * 0.7) * 10;
                g.drawLine((int) x, (int) (y - 22), (int) (x - sw2), (int) y);
                g.drawLine((int) x, (int) (y - 22), (int) (x + sw2), (int) y);
                break;
            case SLAB:
                if (t > delay - 20) {
                    g.setColor(col);
                    g.fill(new Rectangle2D.Double(x - w / 2, y - h, w, h));
                    g.setColor(new Color(240, 220, 70));
                    for (int i = 0; i < 4; i++) g.fill(new Rectangle2D.Double(x - w / 2 + 12 + i * 28, y - h / 2 - 2, 14, 4));
                }
                break;
            case ISLAND:
                if (t > 4) {
                    double k = Math.min(1.0, t / (double) Math.max(1, delay));
                    double iw = w * (0.4 + 0.6 * k), ih = h * (0.4 + 0.6 * k);
                    g.setColor(new Color(130, 90, 60));
                    g.fill(new Ellipse2D.Double(x - iw / 2, y - ih * 0.6, iw, ih * 0.9));
                    g.setColor(col);
                    g.fill(new Ellipse2D.Double(x - iw / 2, y - ih, iw, ih * 0.5));
                }
                break;
            default:
                break;
        }
    }

    private void drawPalm(Graphics2D g) {
        double h0 = Fighter.GROUND_Y;
        g.setColor(new Color(110, 80, 50));
        g.fillRect((int) x - 8, (int) (h0 - 190), 16, 190);
        g.setColor(col);
        for (int i = -2; i <= 2; i++) {
            g.setStroke(new BasicStroke(7));
            g.drawLine((int) x, (int) (h0 - 190), (int) x + i * 36, (int) (h0 - 160 + Math.abs(i) * 14));
        }
        if (!dropped) {
            g.setColor(new Color(200, 70, 30));
            g.fill(new Ellipse2D.Double(x - 10, h0 - 190, 20, 20));
        } else if (!boomed) {
            g.setColor(new Color(200, 70, 30));
            g.fill(new Ellipse2D.Double(x - 12, fy - 12, 24, 24));
        } else {
            double r = 20 + (18 - Math.min(18, life)) * 3;
            g.setColor(new Color(255, 170, 40, 170));
            g.fill(new Ellipse2D.Double(x - r, Fighter.GROUND_Y - r * 1.2, r * 2, r * 2));
        }
    }

    private void drawVan(Graphics2D g) {
        if (t <= delay) {                                       // tanda seru merah di atas musuh
            if ((t / 5) % 2 == 0) {
                g.setFont(new Font("Arial Black", Font.BOLD, 54));
                g.setColor(new Color(235, 30, 30));
                g.drawString("!", (int) tx - 10, Fighter.GROUND_Y - 130);
            }
            return;
        }
        g.setColor(col);
        g.fillRoundRect((int) (x - w / 2), (int) (y - h), (int) w, (int) h - 12, 14, 14);
        g.setColor(new Color(60, 150, 230));
        int wx = dir > 0 ? (int) (x + w / 2 - 54) : (int) (x - w / 2 + 8);
        g.fillRect(wx, (int) (y - h + 10), 46, 28);
        g.setColor(new Color(40, 150, 70));
        g.setFont(new Font("Arial Black", Font.BOLD, 18));
        g.drawString("MBG", (int) (x - 22), (int) (y - h / 2 + 4));
        g.setColor(Color.BLACK);
        g.fill(new Ellipse2D.Double(x - w / 2 + 14, y - 26, 26, 26));
        g.fill(new Ellipse2D.Double(x + w / 2 - 40, y - 26, 26, 26));
    }

    private void drawGavel(Graphics2D g) {
        double k = Math.min(1.0, t / 30.0);
        g.setStroke(new BasicStroke(4));
        g.setColor(new Color(col.getRed(), col.getGreen(), col.getBlue(), (int) (200 * k)));
        g.draw(new Ellipse2D.Double(tx - 60 * k, Fighter.GROUND_Y - 14, 120 * k, 24));
        if (t > 20 && t < delay + 16) {
            double drop = t < delay ? (t - 20) / (double) (delay - 20) : 1;
            double gy = Fighter.GROUND_Y - 220 + drop * 190;
            g.setColor(new Color(150, 110, 70));
            g.fillRect((int) tx - 6, (int) gy - 70, 12, 70);
            g.setColor(new Color(90, 60, 40));
            g.fillRoundRect((int) tx - 40, (int) gy - 20, 80, 36, 10, 10);
        }
    }
}
