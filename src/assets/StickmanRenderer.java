package assets;

import entity.Fighter;
import entity.Fighter.State;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.List;

/** Menggambar karakter Stickman dengan Java2D (tanpa file gambar). */
public class StickmanRenderer {
    private static final BasicStroke OUT = new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final BasicStroke IN = new BasicStroke(5.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private final List<double[]> segs = new ArrayList<>();

    private void seg(double x1, double y1, double x2, double y2) {
        segs.add(new double[]{x1, y1, x2, y2});
    }

    /** Gambar semua garis: outline hitam dulu, baru warna, agar sambungan terlihat rapi. */
    private void flush(Graphics2D g, Color c) {
        g.setStroke(OUT);
        g.setColor(Color.BLACK);
        for (double[] s : segs) g.draw(new Line2D.Double(s[0], s[1], s[2], s[3]));
        g.setStroke(IN);
        g.setColor(c);
        for (double[] s : segs) g.draw(new Line2D.Double(s[0], s[1], s[2], s[3]));
        segs.clear();
    }

    private void head(Graphics2D g, double hx, double hy, Color c, int d) {
        g.setColor(Color.BLACK);
        g.fill(new Ellipse2D.Double(hx - 12, hy - 12, 24, 24));
        g.setColor(c);
        g.fill(new Ellipse2D.Double(hx - 9, hy - 9, 18, 18));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(hx + d * 4 - 3, hy - 3.5, 6, 6));
        g.setColor(Color.BLACK);
        g.fill(new Ellipse2D.Double(hx + d * 5 - 1.2, hy - 2, 2.6, 2.6));
    }

    public void draw(Graphics2D g, Fighter f, long tick) {
        Color col = f.data.color;
        int d = f.facingRight ? 1 : -1;
        double x = f.x, y = f.y;
        State s = f.state;

        // bayangan di tanah
        double sw = 44 - Math.min(24, (Fighter.GROUND_Y - y) * 0.15);
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(new Ellipse2D.Double(x - sw / 2, Fighter.GROUND_Y - 5, sw, 10));

        if (s == State.DEFEAT) {
            drawDefeated(g, x, y, d, col);
            g.setStroke(new BasicStroke(1));
            return;
        }

        boolean crouch = (s == State.CROUCH);
        double bob = 0;
        if (s == State.IDLE) bob = Math.sin(tick * 0.12) * 1.5;
        if (s == State.VICTORY) bob = -Math.abs(Math.sin(tick * 0.2)) * 14;
        double p = f.actionTotal > 0 ? 1.0 - f.actionFrames / (double) f.actionTotal : 0;
        double ext = Math.sin(p * Math.PI);

        double lean = 0;
        if (s == State.HIT) lean = -9;
        if (s == State.SKILL2) lean = 10;
        if (s == State.ATTACK) lean = 4 * ext;

        double hipY = y - (crouch ? 24 : 38) + bob;
        double shY = hipY - (crouch ? 28 : 36);
        double shX = x + d * lean;
        double headX = shX + d * (s == State.HIT ? -3 : 2);
        double headY = shY - 14;

        // ----- kaki -----
        double fy = y + (s == State.VICTORY ? bob : 0);
        double ffx = x + d * 12, ffy = fy, bfx = x - d * 12, bfy = fy;
        switch (s) {
            case WALK: {
                double sw2 = Math.sin(tick * 0.3) * 16;
                double cs = Math.cos(tick * 0.3);
                ffx = x + d * sw2;
                bfx = x - d * sw2;
                ffy = fy - Math.max(0, cs) * 5;
                bfy = fy - Math.max(0, -cs) * 5;
                break;
            }
            case JUMP:
                ffx = x + d * 12; ffy = y - 14;
                bfx = x - d * 8;  bfy = y - 8;
                break;
            case CROUCH:
                ffx = x + d * 20; bfx = x - d * 18;
                break;
            case SKILL2:
                ffx = x + d * 52; ffy = hipY - 4;
                bfx = x - d * 14;
                break;
            case ATTACK:
                ffx = x + d * 16; bfx = x - d * 16;
                break;
            case HIT:
                ffx = x + d * 6; bfx = x - d * 16;
                break;
            case BLOCK:
                ffx = x + d * 14; bfx = x - d * 14;
                break;
            default:
                break;
        }

        // ----- tangan -----
        double fhx = shX + d * 18, fhy = shY + 10, bhx = shX + d * 8, bhy = shY + 14;
        switch (s) {
            case ATTACK:
                fhx = shX + d * (14 + 48 * ext); fhy = shY + 4;
                break;
            case SKILL1:
                fhx = shX + d * (18 + 22 * ext); fhy = shY + 8;
                bhx = shX + d * (14 + 18 * ext); bhy = shY + 10;
                double rr = 8 + 20 * ext;   // aura energi di tangan
                g.setColor(new Color(col.getRed(), col.getGreen(), col.getBlue(), 110));
                g.fill(new Ellipse2D.Double(fhx - rr, fhy - rr, rr * 2, rr * 2));
                break;
            case SKILL2:
                fhx = shX + d * 30; fhy = shY - 22;
                bhx = shX - d * 16; bhy = shY + 10;
                break;
            case BLOCK:
                fhx = shX + d * 14; fhy = shY - 10;
                bhx = shX + d * 10; bhy = shY - 4;
                break;
            case HIT:
                fhx = shX - d * 16; fhy = shY + 20;
                bhx = shX - d * 22; bhy = shY + 14;
                break;
            case VICTORY:
                fhx = shX + d * 10; fhy = shY - 30;
                bhx = shX - d * 10; bhy = shY - 30;
                break;
            case WALK: {
                double sw3 = Math.sin(tick * 0.3) * 10;
                fhx = shX + d * (14 - sw3);
                bhx = shX + d * (8 + sw3);
                break;
            }
            default:
                break;
        }

        seg(x, hipY, shX, shY);          // badan
        seg(x, hipY, ffx, ffy);          // kaki depan
        seg(x, hipY, bfx, bfy);          // kaki belakang
        seg(shX, shY, fhx, fhy);         // tangan depan
        seg(shX, shY, bhx, bhy);         // tangan belakang
        flush(g, col);
        head(g, headX, headY, col, d);
        g.setStroke(new BasicStroke(1));
    }

    private void drawDefeated(Graphics2D g, double x, double y, int d, Color col) {
        double gy = y - 7;
        seg(x - d * 30, gy, x + d * 8, gy);            // badan terbaring
        seg(x + d * 8, gy, x + d * 46, gy - 2);        // kaki
        seg(x + d * 8, gy, x + d * 38, gy - 9);
        seg(x - d * 22, gy, x - d * 6, gy - 11);       // tangan
        flush(g, col);
        head(g, x - d * 43, gy, col, d);
    }
}
