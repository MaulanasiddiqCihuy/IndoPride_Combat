package assets;

import entity.Fighter;
import entity.Fighter.State;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import model.CharacterData;

/**
 * Musuh Petualangan: tikus pixel-art 2D. Semua sprite digambar lewat kode (tanpa file gambar)
 * ke kanvas kecil piksel demi piksel, diberi outline gelap, lalu diperbesar tanpa blur.
 * Ada animasi: diam, jalan, lompat, jongkok, pukul (pakai tangan), blok, kena pukul, menang, kalah.
 * Tikus bos lebih besar dan membawa tongkat kayu.
 */
public class RatRenderer {
    private static final int PX = 2;                       // ukuran 1 piksel seni di layar
    private static final int LW = 64, LH = 52;             // kanvas logis (sebelum skala bos)
    private static final int AX = 26, GROUND = 47;         // titik tumpu (x tengah, baris tanah)
    private static final double BOSS_SCALE = 1.28;
    private static final int OUTLINE = 0xFF1C1618;

    private static final Map<String, BufferedImage> cache = new HashMap<>();

    // ------------------------------------------------------------------ palet
    private static int c(int r, int g, int b) {
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static class Pal {
        int fur = c(122, 116, 112), furDark = c(88, 84, 82), furLight = c(150, 144, 138);
        int pink = c(222, 150, 140), pinkDark = c(196, 112, 112), tail = c(214, 146, 138);
        int hat = c(126, 112, 80), hatDark = c(92, 80, 58);
        int scarf = c(134, 92, 62), scarfDark = c(98, 66, 46);
        int shirt = c(142, 140, 100), shirtDark = c(112, 110, 80), vest = c(84, 88, 72);
        int pants = c(98, 80, 58), pantsDark = c(70, 56, 42), patch = c(150, 124, 80);
        int bandage = c(214, 204, 160), eye = c(18, 14, 16), white = c(245, 245, 240);
        int whisker = c(222, 222, 214), stick = c(150, 100, 52), stickLight = c(196, 146, 84), stickDark = c(98, 62, 32);
        int steel = c(138, 142, 154), steelDark = c(88, 92, 104), steelLight = c(190, 194, 204);
        boolean helmet, headband;
    }

    private static Pal palette(int kind, int variant) {
        return palette(kind, variant, -1);
    }

    private static Pal palette(int kind, int variant, int skin) {
        Pal p = basePalette(kind, variant);
        applySkin(p, kind, variant, skin);
        return p;
    }

    // ------------------------------------------------------------------ skin per peta / babak
    /** {fur, furDark, furLight, hat, hatDark, scarf, scarfDark, shirt, shirtDark, vest, pants, pantsDark, headband(0/1)} */
    private static final int[][] SKINS = {
        // 0 Jawa Tengah - batik sogan (cokelat emas, blangkon)
        {rgb(140, 108, 78), rgb(104, 76, 54), rgb(170, 134, 100), rgb(160, 112, 36), rgb(116, 78, 24), rgb(128, 36, 40), rgb(92, 26, 30), rgb(204, 176, 112), rgb(164, 138, 84), rgb(96, 64, 40), rgb(74, 58, 44), rgb(52, 40, 30), 0},
        // 1 Jawa Barat - hijau lembah (iket biru tua)
        {rgb(112, 120, 104), rgb(80, 88, 74), rgb(140, 148, 130), rgb(40, 60, 116), rgb(26, 40, 82), rgb(70, 140, 86), rgb(46, 100, 60), rgb(92, 146, 100), rgb(66, 112, 74), rgb(48, 70, 52), rgb(60, 62, 74), rgb(40, 42, 54), 1},
        // 2 Cibadak - biru sungai (topi tosca, syal kuning)
        {rgb(120, 130, 144), rgb(86, 94, 108), rgb(150, 160, 174), rgb(64, 152, 172), rgb(40, 110, 128), rgb(232, 192, 64), rgb(182, 144, 40), rgb(62, 112, 146), rgb(44, 82, 112), rgb(40, 60, 82), rgb(50, 56, 72), rgb(34, 38, 52), 0},
        // 3 Yogyakarta - putih emas (candi)
        {rgb(176, 166, 154), rgb(138, 128, 118), rgb(204, 196, 184), rgb(224, 202, 122), rgb(176, 152, 84), rgb(204, 62, 62), rgb(150, 42, 44), rgb(238, 232, 216), rgb(196, 188, 170), rgb(152, 62, 52), rgb(112, 92, 72), rgb(80, 64, 50), 1},
        // 4 Solo - ungu taman (syal jingga)
        {rgb(132, 112, 134), rgb(96, 78, 100), rgb(160, 140, 164), rgb(112, 72, 142), rgb(80, 50, 104), rgb(232, 152, 62), rgb(180, 108, 36), rgb(172, 132, 192), rgb(134, 98, 154), rgb(72, 52, 84), rgb(62, 52, 72), rgb(42, 34, 52), 0},
        // 5 Surakarta kota malam - gelap, syal cyan
        {rgb(86, 90, 104), rgb(58, 62, 76), rgb(114, 118, 134), rgb(40, 40, 52), rgb(24, 24, 34), rgb(60, 192, 204), rgb(36, 140, 152), rgb(52, 62, 84), rgb(34, 42, 60), rgb(30, 34, 48), rgb(38, 42, 58), rgb(24, 26, 38), 1},
        // 6 Jakarta - metropolis (topi proyek oranye, kemeja biru)
        {rgb(152, 152, 152), rgb(116, 116, 116), rgb(180, 180, 180), rgb(236, 132, 32), rgb(184, 92, 20), rgb(242, 242, 242), rgb(196, 196, 196), rgb(72, 112, 204), rgb(50, 82, 160), rgb(40, 50, 72), rgb(52, 62, 102), rgb(36, 44, 76), 0},
        // 7 Mode Bertahan / cadangan - merah neon
        {rgb(120, 96, 96), rgb(86, 62, 64), rgb(148, 122, 122), rgb(212, 52, 62), rgb(150, 30, 40), rgb(60, 220, 120), rgb(36, 160, 84), rgb(170, 70, 80), rgb(124, 46, 56), rgb(60, 36, 40), rgb(70, 50, 54), rgb(48, 34, 38), 1},
    };

    private static int rgb(int r, int g, int b) {
        return c(r, g, b);
    }

    private static void applySkin(Pal p, int kind, int variant, int skin) {
        if (skin < 0) return;
        int[] k = SKINS[skin % SKINS.length];
        p.fur = k[0];
        p.furDark = k[1];
        p.furLight = k[2];
        p.scarf = k[5];
        p.scarfDark = k[6];
        p.shirt = k[7];
        p.shirtDark = k[8];
        p.vest = k[9];
        p.pants = k[10];
        p.pantsDark = k[11];
        if (kind == 2) return;                   // bos tetap berhelm baja, hanya warna badan & syal yang ikut peta
        p.hat = k[3];
        p.hatDark = k[4];
        p.headband = k[12] == 1;
        if (variant == 1) {                      // kroco ke-2: topi & syal ditukar
            int t = p.hat; p.hat = p.scarf; p.scarf = t;
            t = p.hatDark; p.hatDark = p.scarfDark; p.scarfDark = t;
        } else if (variant == 2) {               // kroco ke-3: ikat kepala beda & bulu lebih gelap
            p.headband = !p.headband;
            p.fur = p.furDark;
        }
    }

    private static Pal basePalette(int kind, int variant) {
        Pal p = new Pal();
        if (kind == 2) {                     // BOS: bulu gelap, helm baja, syal merah
            p.fur = c(92, 84, 86);
            p.furDark = c(64, 58, 62);
            p.furLight = c(120, 110, 112);
            p.scarf = c(176, 44, 44);
            p.scarfDark = c(128, 30, 34);
            p.shirt = c(110, 40, 44);
            p.shirtDark = c(80, 30, 34);
            p.vest = c(58, 50, 48);
            p.pants = c(62, 54, 54);
            p.pantsDark = c(42, 36, 38);
            p.patch = c(96, 84, 76);
            p.helmet = true;
            return p;
        }
        switch (variant) {
            case 1:                          // topi biru, syal merah, bulu kecokelatan
                p.fur = c(128, 112, 98);
                p.furDark = c(94, 80, 70);
                p.hat = c(62, 84, 124);
                p.hatDark = c(40, 56, 88);
                p.scarf = c(176, 64, 56);
                p.scarfDark = c(130, 44, 42);
                p.shirt = c(120, 128, 140);
                p.shirtDark = c(90, 96, 108);
                p.vest = c(70, 64, 60);
                break;
            case 2:                          // ikat kepala merah, bulu abu gelap
                p.fur = c(98, 98, 108);
                p.furDark = c(70, 70, 80);
                p.hat = c(184, 62, 52);
                p.hatDark = c(130, 40, 36);
                p.scarf = c(70, 110, 84);
                p.scarfDark = c(48, 78, 60);
                p.shirt = c(150, 120, 90);
                p.shirtDark = c(118, 92, 68);
                p.vest = c(60, 70, 62);
                p.headband = true;
                break;
            default:                         // seperti gambar referensi: topi zaitun, syal cokelat
                break;
        }
        return p;
    }

    // ------------------------------------------------------------------ kanvas piksel
    private static class Cv {
        final int w, h;
        final int[] px;
        final double f;

        Cv(double f) {
            this.f = f;
            w = (int) Math.round(LW * f);
            h = (int) Math.round(LH * f);
            px = new int[w * h];
        }

        int s(double v) {
            return (int) Math.round(v * f);
        }

        void set(int x, int y, int col) {
            if (x >= 0 && y >= 0 && x < w && y < h) px[y * w + x] = col;
        }

        /** Persegi dalam koordinat logis. */
        void r(double x, double y, double rw, double rh, int col) {
            int x0 = s(x), y0 = s(y), x1 = s(x + rw), y1 = s(y + rh);
            if (x1 <= x0) x1 = x0 + 1;
            if (y1 <= y0) y1 = y0 + 1;
            for (int yy = y0; yy < y1; yy++) for (int xx = x0; xx < x1; xx++) set(xx, yy, col);
        }

        /** Satu baris piksel: y, x0..x1 (inklusif). */
        void row(double y, double x0, double x1, int col) {
            r(x0, y, x1 - x0 + 1, 1, col);
        }

        void line(double x0, double y0, double x1, double y1, double th, int col) {
            int ax = s(x0), ay = s(y0), bx = s(x1), by = s(y1);
            int t = Math.max(1, s(th));
            int dx = Math.abs(bx - ax), dy = -Math.abs(by - ay);
            int sx = ax < bx ? 1 : -1, sy = ay < by ? 1 : -1;
            int err = dx + dy;
            while (true) {
                for (int yy = 0; yy < t; yy++) for (int xx = 0; xx < t; xx++) set(ax + xx - t / 2, ay + yy - t / 2, col);
                if (ax == bx && ay == by) break;
                int e2 = 2 * err;
                if (e2 >= dy) {
                    err += dy;
                    ax += sx;
                }
                if (e2 <= dx) {
                    err += dx;
                    ay += sy;
                }
            }
        }

        BufferedImage toImage() {
            // outline gelap di sekeliling bentuk
            int[] out = px.clone();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if (px[y * w + x] != 0) continue;
                    boolean near = (x > 0 && px[y * w + x - 1] != 0) || (x < w - 1 && px[y * w + x + 1] != 0)
                            || (y > 0 && px[(y - 1) * w + x] != 0) || (y < h - 1 && px[(y + 1) * w + x] != 0);
                    if (near) out[y * w + x] = OUTLINE;
                }
            }
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            img.setRGB(0, 0, w, h, out, 0, w);
            return img;
        }
    }

    // ------------------------------------------------------------------ pose
    private static class Pose {
        int bob, lean;               // turun & condong badan atas
        int fx = 36, fy = 28;        // tangan depan (yang memukul / memegang tongkat)
        int rx = 32, ry = 31;        // tangan belakang
        int bx, fo, blift, flift;    // posisi & angkat kaki belakang / depan
        int tail;                    // goyang ekor
        int eyes;                    // 0 terbuka, 1 tertutup (X), 2 menyipit
        boolean mouth;               // mulut terbuka
        int tipX = 7, tipY = -18;    // ujung tongkat relatif terhadap tangan depan (bos)
    }

    private static Pose pose(State s, int ph) {
        Pose p = new Pose();
        switch (s) {
            case WALK:
                p.bob = (ph % 2 == 1) ? 1 : 0;
                p.bx = new int[]{-2, 0, 2, 0}[ph];
                p.fo = new int[]{2, 0, -2, 0}[ph];
                p.blift = ph == 2 ? 1 : 0;
                p.flift = ph == 0 ? 1 : 0;
                p.tail = new int[]{0, 1, 0, -1}[ph];
                p.fy = 28 + (ph % 2);
                break;
            case JUMP:
                p.blift = 3;
                p.flift = 4;
                p.bx = -2;
                p.fo = 2;
                p.fx = 38;
                p.fy = 24;
                p.rx = 33;
                p.ry = 26;
                p.tail = 1;
                p.tipX = 8;
                p.tipY = -17;
                break;
            case CROUCH:
                p.bob = 6;
                p.fy = 27;
                p.ry = 30;
                break;
            case ATTACK:
                if (ph == 0) {
                    p.lean = -2;
                    p.fx = 27;
                    p.fy = 29;
                    p.rx = 35;
                    p.ry = 27;
                    p.bx = -1;
                    p.fo = -1;
                    p.tipX = -9;
                    p.tipY = -15;
                } else if (ph == 1) {
                    p.lean = 3;
                    p.fx = 45;
                    p.fy = 26;
                    p.rx = 31;
                    p.ry = 30;
                    p.bx = -2;
                    p.fo = 2;
                    p.mouth = true;
                    p.tipX = 14;
                    p.tipY = 12;
                    p.fx = 41;
                    p.fy = 23;
                } else {
                    p.lean = 1;
                    p.fx = 41;
                    p.fy = 27;
                    p.rx = 33;
                    p.ry = 30;
                    p.tipX = 12;
                    p.tipY = 13;
                }
                break;
            case SKILL2:
                if (ph == 0) {
                    p.lean = -3;
                    p.fx = 26;
                    p.fy = 30;
                    p.rx = 34;
                    p.ry = 28;
                    p.bx = -1;
                    p.tipX = -2;
                    p.tipY = -17;
                } else if (ph == 1) {
                    p.lean = 4;
                    p.fx = 45;
                    p.fy = 27;
                    p.rx = 41;
                    p.ry = 30;
                    p.bx = -3;
                    p.fo = 3;
                    p.mouth = true;
                    p.tipX = 22;
                    p.tipY = -1;
                } else {
                    p.lean = 1;
                    p.fx = 41;
                    p.fy = 27;
                    p.rx = 33;
                    p.ry = 30;
                    p.tipX = 10;
                    p.tipY = -8;
                }
                break;
            case BLOCK:
                p.lean = -1;
                p.fx = 35;
                p.fy = 20;
                p.rx = 32;
                p.ry = 22;
                p.eyes = 2;
                p.tipX = 3;
                p.tipY = -16;
                break;
            case HIT:
                p.lean = -3;
                p.fx = 29;
                p.fy = 33;
                p.rx = 26;
                p.ry = 32;
                p.eyes = 1;
                p.mouth = true;
                p.tail = 1;
                p.tipX = -6;
                p.tipY = 10;
                break;
            case DEFEAT:
                p.lean = -2;
                p.fx = 28;
                p.fy = 34;
                p.rx = 25;
                p.ry = 33;
                p.eyes = 1;
                p.tipX = -8;
                p.tipY = 8;
                break;
            case VICTORY:
                p.bob = ph;
                p.fx = 38;
                p.fy = 13;
                p.mouth = true;
                p.tail = ph == 0 ? 1 : -1;
                p.tipX = 3;
                p.tipY = -19;
                break;
            default:   // IDLE (dan SKILL1 yang tidak dipakai tikus)
                p.bob = (ph >= 2) ? 1 : 0;
                p.tail = new int[]{0, 1, 1, 0}[ph % 4];
                break;
        }
        return p;
    }

    private static int phase(Fighter f, long tick) {
        int el = f.actionTotal - f.actionFrames;
        switch (f.state) {
            case IDLE: return (int) ((tick / 14) % 4);
            case WALK: return (int) ((tick / 7) % 4);
            case VICTORY: return (int) ((tick / 14) % 2);
            case ATTACK: return el < 6 ? 0 : (el < 12 ? 1 : 2);
            case SKILL2: return el < 4 ? 0 : (el <= 18 ? 1 : 2);
            default: return 0;
        }
    }

    // ------------------------------------------------------------------ menggambar tikus ke kanvas
    private static BufferedImage build(int kind, int variant, int skin, State st, int ph) {
        Pal pl = palette(kind, variant, skin);
        Pose po = pose(st, ph);
        boolean boss = kind == 2;
        Cv cv = new Cv(boss ? BOSS_SCALE : 1.0);
        int ox = po.lean, oy = po.bob;

        // ---- ekor (di belakang semuanya) ----
        double[] tx = {18, 14, 11, 9, 9, 10, 12};
        double[] ty = {38, 39, 38, 35, 31, 27, 24};
        double[] wv = {0, 0, 0, 0.5, 1, 1.5, 2};
        for (int i = 0; i + 1 < tx.length; i++) {
            cv.line(tx[i] + po.tail * wv[i], ty[i] + oy, tx[i + 1] + po.tail * wv[i + 1], ty[i + 1] + oy, 2, pl.tail);
        }
        cv.r(tx[6] + po.tail * 2, ty[6] + oy, 1.5, 1.5, pl.pinkDark);

        // ---- tangan belakang ----
        arm(cv, pl, 21 + ox, 27 + oy, po.rx + ox, po.ry + oy, pl.shirtDark);

        // ---- kaki belakang ----
        leg(cv, pl, 19 + po.bx, po.blift, oy, false);

        // ---- badan: baju, rompi, celana robek ----
        cv.row(24 + oy, 20 + ox, 29 + ox, pl.shirt);
        for (int y = 25; y <= 35; y++) cv.row(y + oy, 18 + ox, 31 + ox, pl.shirt);
        for (int y = 25; y <= 35; y++) {
            cv.row(y + oy, 18 + ox, 21 + ox, pl.vest);
            cv.row(y + oy, 28 + ox, 31 + ox, pl.vest);
        }
        cv.r(19 + ox, 29 + oy, 2, 2, pl.shirtDark);               // tambalan / noda
        cv.r(29 + ox, 31 + oy, 2, 2, pl.shirtDark);
        for (int x = 18; x <= 31; x += 2) cv.set(cv.s(x + ox), cv.s(36 + oy) - 1, 0);   // ujung baju sobek
        int hx = ox / 2;
        cv.row(36 + oy, 18 + hx, 31 + hx, pl.pantsDark);          // sabuk
        for (int y = 37; y <= 40; y++) cv.row(y + oy, 18 + hx, 31 + hx, pl.pants);
        cv.r(25 + hx, 38 + oy, 3, 2, pl.patch);                   // tambalan celana
        cv.r(19 + hx, 39 + oy, 1, 1, pl.pantsDark);

        // ---- kaki depan ----
        leg(cv, pl, 26 + po.fo, po.flift, oy, true);

        // ---- syal ----
        cv.r(22 + ox, 22 + oy, 10, 3, pl.scarf);
        cv.r(24 + ox, 25 + oy, 5, 2, pl.scarf);
        cv.r(25 + ox, 27 + oy, 3, 1, pl.scarfDark);
        cv.r(16 + ox, 21 + oy, 6, 2, pl.scarfDark);               // ujung syal berkibar di belakang
        cv.r(15 + ox, 23 + oy, 3, 2, pl.scarfDark);
        if (boss) {                                               // pelindung bahu baja
            cv.r(26 + ox, 23 + oy, 6, 2, pl.steel);
            cv.r(26 + ox, 23 + oy, 6, 1, pl.steelLight);
        }

        // ---- telinga ----
        int[][] ear = {{4, 20, 23}, {5, 19, 24}, {6, 18, 24}, {7, 18, 24}, {8, 18, 24}, {9, 19, 24}, {10, 20, 24}};
        for (int e = 0; e < 2; e++) {
            int dx = e * 13;
            for (int[] r : ear) cv.row(r[0] + oy, r[1] + dx + ox, r[2] + dx + ox, pl.fur);
            cv.r(19 + dx + ox, 6 + oy, 3, 3, pl.pink);
            cv.r(19 + dx + ox, 8 + oy, 3, 1, pl.pinkDark);
        }

        // ---- kepala ----
        int[][] head = {{9, 23, 31}, {10, 22, 33}, {11, 21, 34}, {12, 20, 34}, {13, 20, 35}, {14, 20, 36},
                {15, 20, 37}, {16, 20, 39}, {17, 20, 40}, {18, 20, 40}, {19, 20, 39}, {20, 21, 37}, {21, 22, 34},
                {22, 23, 32}};
        for (int[] r : head) cv.row(r[0] + oy, r[1] + ox, r[2] + ox, pl.fur);
        for (int y = 17; y <= 21; y++) {                           // bayangan titik-titik di pipi (gaya referensi)
            for (int x = 24; x <= 32; x++) if ((x + y) % 2 == 0 && y >= 18) cv.r(x + ox, y + oy, 1, 1, pl.furDark);
        }
        cv.row(21 + oy, 24 + ox, 32 + ox, pl.furDark);
        cv.r(39 + ox, 16 + oy, 2, 2, pl.pinkDark);                 // hidung
        cv.set(cv.s(39 + ox), cv.s(16 + oy), pl.pink);
        // luka goresan di pipi
        cv.line(25 + ox, 13 + oy, 28 + ox, 17 + oy, 1, c(214, 150, 142));
        // mata
        if (po.eyes == 1) {
            int ex = 30 + ox, ey = 13 + oy;
            cv.r(ex, ey, 1, 1, pl.eye);
            cv.r(ex + 2, ey, 1, 1, pl.eye);
            cv.r(ex + 1, ey + 1, 1, 1, pl.eye);
            cv.r(ex, ey + 2, 1, 1, pl.eye);
            cv.r(ex + 2, ey + 2, 1, 1, pl.eye);
        } else if (po.eyes == 2) {
            cv.r(30 + ox, 14 + oy, 3, 1, pl.eye);
        } else {
            cv.r(30 + ox, 13 + oy, 3, 2, pl.eye);
            cv.r(31 + ox, 13 + oy, 1, 1, pl.white);
            cv.line(28 + ox, 11 + oy, 33 + ox, 13 + oy, 1, pl.furDark);   // alis marah
        }
        // mulut
        if (po.mouth) {
            cv.r(34 + ox, 19 + oy, 4, 3, c(60, 20, 28));
            cv.r(34 + ox, 19 + oy, 4, 1, pl.white);
        } else {
            cv.row(20 + oy, 34 + ox, 38 + ox, c(64, 44, 44));
            cv.set(cv.s(38 + ox), cv.s(19 + oy), c(64, 44, 44));
            if (boss) cv.r(36 + ox, 21 + oy, 1, 1, c(240, 200, 60));       // gigi emas
        }
        // kumis
        cv.line(41 + ox, 18 + oy, 47 + ox, 16 + oy, 1, pl.whisker);
        cv.line(41 + ox, 19 + oy, 48 + ox, 19 + oy, 1, pl.whisker);
        cv.line(41 + ox, 20 + oy, 47 + ox, 22 + oy, 1, pl.whisker);

        // ---- topi / helm / ikat kepala ----
        if (pl.helmet) {
            cv.row(4 + oy, 25 + ox, 31 + ox, pl.steel);
            cv.row(5 + oy, 23 + ox, 33 + ox, pl.steel);
            cv.row(6 + oy, 22 + ox, 34 + ox, pl.steel);
            cv.row(7 + oy, 21 + ox, 35 + ox, pl.steel);
            cv.row(8 + oy, 20 + ox, 36 + ox, pl.steelDark);
            cv.row(9 + oy, 19 + ox, 37 + ox, pl.steelDark);
            cv.r(27 + ox, 3 + oy, 3, 6, pl.steelLight);
            cv.r(23 + ox, 6 + oy, 1, 1, pl.steelLight);
            cv.r(33 + ox, 6 + oy, 1, 1, pl.steelLight);
            cv.r(22 + ox, 4 + oy, 2, 1, pl.steelLight);
        } else if (pl.headband) {
            cv.row(8 + oy, 21 + ox, 34 + ox, pl.hat);
            cv.row(9 + oy, 20 + ox, 35 + ox, pl.hat);
            cv.row(10 + oy, 20 + ox, 35 + ox, pl.hatDark);
            cv.r(18 + ox, 9 + oy, 3, 2, pl.hat);                    // ujung ikat kepala
            cv.r(16 + ox, 10 + oy, 3, 2, pl.hatDark);
        } else {
            cv.row(5 + oy, 24 + ox, 32 + ox, pl.hat);
            cv.row(6 + oy, 22 + ox, 34 + ox, pl.hat);
            cv.row(7 + oy, 21 + ox, 35 + ox, pl.hat);
            cv.row(8 + oy, 20 + ox, 36 + ox, pl.hat);
            cv.row(9 + oy, 19 + ox, 37 + ox, pl.hatDark);
            cv.r(26 + ox, 6 + oy, 3, 2, pl.hatDark);                // tambalan topi
            cv.r(32 + ox, 5 + oy, 1, 1, pl.hatDark);
        }

        // ---- tangan depan (+ tongkat untuk bos) ----
        if (boss) {
            double gx = po.fx + ox, gy = po.fy + oy;
            double tipx = gx + po.tipX, tipy = gy + po.tipY;
            double k = 4.0 / Math.max(1.0, Math.hypot(po.tipX, po.tipY));
            double bx0 = gx - po.tipX * k, by0 = gy - po.tipY * k;       // pangkal tongkat menonjol di belakang genggaman
            cv.line(bx0, by0, tipx, tipy, 3.0, pl.stickDark);
            cv.line(bx0, by0 - 0.6, tipx, tipy - 0.6, 1.5, pl.stick);
            cv.line(bx0 + po.tipX * 0.35, by0 + po.tipY * 0.35 - 1.2, tipx - po.tipX * 0.3, tipy - po.tipY * 0.3 - 1.2,
                    1, pl.stickLight);
            cv.r(tipx - 1.5, tipy - 1.5, 3, 3, pl.stickLight);           // kepala tongkat lebih besar
        }
        arm(cv, pl, 29 + ox, 27 + oy, po.fx + ox, po.fy + oy, pl.shirt);

        return cv.toImage();
    }

    private static void arm(Cv cv, Pal pl, double sx, double sy, double hx, double hy, int sleeve) {
        cv.line(sx, sy, hx, hy, 3, sleeve);
        double bxx = sx + (hx - sx) * 0.78, byy = sy + (hy - sy) * 0.78;
        cv.r(bxx - 1.5, byy - 1, 3, 2, pl.bandage);                      // perban di pergelangan
        cv.r(hx - 1.5, hy - 2, 4, 4, pl.fur);                            // kepalan tangan
        cv.r(hx - 1.5, hy - 2, 4, 1, pl.furLight);
        cv.r(hx + 1, hy - 1, 1, 3, pl.furDark);
    }

    private static void leg(Cv cv, Pal pl, int x, int lift, int oy, boolean front) {
        int top = 37 + oy - lift;
        int bottom = 44 - lift;
        for (int y = top; y <= bottom; y++) cv.row(y, x, x + 4, y == bottom && front ? pl.pantsDark : pl.pants);
        cv.set(cv.s(x + 1), cv.s(bottom), pl.pantsDark);
        cv.row(45 - lift, x, x + 6, pl.pink);                            // telapak kaki merah muda
        cv.row(46 - lift, x, x + 7, pl.pinkDark);
    }

    private static BufferedImage frame(int kind, int variant, int skin, State st, int ph) {
        State key = st;
        if (st == State.SKILL1) key = State.IDLE;
        String k = kind + "|" + variant + "|" + skin + "|" + key + "|" + ph;
        BufferedImage img = cache.get(k);
        if (img == null) {
            img = build(kind, variant, skin, key, ph);
            if (key == State.DEFEAT) img = cropToContent(rotateLeft(img));
            cache.put(k, img);
        }
        return img;
    }

    /** Putar 90 derajat berlawanan arah jarum jam (tikus jatuh telentang). */
    private static BufferedImage rotateLeft(BufferedImage src) {
        int w = src.getWidth(), h = src.getHeight();
        BufferedImage out = new BufferedImage(h, w, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) out.setRGB(y, w - 1 - x, src.getRGB(x, y));
        return out;
    }

    /** Memotong gambar sampai tepat seukuran isinya (agar tikus yang rebah menempel di tanah). */
    private static BufferedImage cropToContent(BufferedImage src) {
        int x0 = src.getWidth(), y0 = src.getHeight(), x1 = -1, y1 = -1;
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                if ((src.getRGB(x, y) >>> 24) != 0) {
                    x0 = Math.min(x0, x);
                    x1 = Math.max(x1, x);
                    y0 = Math.min(y0, y);
                    y1 = Math.max(y1, y);
                }
            }
        }
        if (x1 < 0) return src;
        return src.getSubimage(x0, y0, x1 - x0 + 1, y1 - y0 + 1);
    }

    // ------------------------------------------------------------------ API gambar
    public static void draw(Graphics2D g, Fighter f, long tick) {
        CharacterData d = f.data;
        double sc = d.ratKind == 2 ? BOSS_SCALE : 1.0;
        int dir = f.facingRight ? 1 : -1;
        State st = f.state;
        int ph = phase(f, tick);
        BufferedImage img = frame(d.ratKind, d.ratVariant, d.ratSkin, st, ph);

        double shw = (d.ratKind == 2 ? 62 : 46) - Math.min(26, (Fighter.GROUND_Y - f.y) * 0.15);
        g.setColor(new Color(0, 0, 0, 80));
        g.fill(new Ellipse2D.Double(f.x - shw / 2, Fighter.GROUND_Y - 5, shw, 10));

        Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        int w = img.getWidth() * PX, h = img.getHeight() * PX;
        int top, left;
        if (st == State.DEFEAT) {
            // gambar sudah diputar & dipotong: punggung menempel di tanah, kepala di kiri
            top = (int) f.y - h + 3;
            left = (int) f.x - w / 2;
        } else {
            int groundRow = (int) Math.round(GROUND * sc);
            top = (int) f.y - groundRow * PX;
            left = (int) f.x - (int) Math.round(AX * sc) * PX;
        }
        if (dir > 0) {
            g.drawImage(img, left, top, w, h, null);
        } else if (st == State.DEFEAT) {
            g.drawImage(img, left + w, top, -w, h, null);
        } else {
            int ax = (int) Math.round(AX * sc) * PX;
            g.drawImage(img, (int) f.x + ax, top, -w, h, null);
        }
        if (old != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old);
    }

    /** Menggambar tikus berdiri (pose diam) di titik (cx, groundY) dengan skala piksel bebas. Dipakai di UI. */
    public static void drawIdle(Graphics2D g, int kind, int variant, double cx, double groundY, int pxScale, boolean faceRight,
                                long tick) {
        drawIdle(g, kind, variant, -1, cx, groundY, pxScale, faceRight, tick);
    }

    /** Sama seperti di atas, dengan skin peta (0..7; -1 = tanpa skin). */
    public static void drawIdle(Graphics2D g, int kind, int variant, int skin, double cx, double groundY, int pxScale,
                                boolean faceRight, long tick) {
        double sc = kind == 2 ? BOSS_SCALE : 1.0;
        BufferedImage img = frame(kind, variant, skin, State.IDLE, (int) ((tick / 14) % 4));
        int w = img.getWidth() * pxScale, h = img.getHeight() * pxScale;
        int ground = (int) Math.round(GROUND * sc) * pxScale;
        int ax = (int) Math.round(AX * sc) * pxScale;
        Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        int top = (int) groundY - ground;
        if (faceRight) g.drawImage(img, (int) cx - ax, top, w, h, null);
        else g.drawImage(img, (int) cx + ax, top, -w, h, null);
        if (old != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old);
    }

    /** Potret (kepala & bahu) untuk HUD. */
    public static void drawPortrait(Graphics2D g, CharacterData d, int x, int y, int w, int h) {
        boolean boss = d.ratKind == 2;
        g.setPaint(new GradientPaint(0, y, boss ? new Color(120, 30, 34) : new Color(70, 64, 90), 0, y + h,
                new Color(15, 15, 30)));
        g.fillRect(x, y, w, h);
        BufferedImage img = frame(d.ratKind, d.ratVariant, d.ratSkin, State.IDLE, 0);
        double sc = boss ? BOSS_SCALE : 1.0;
        int sx1 = (int) Math.round(13 * sc), sy1 = (int) Math.round(1 * sc);
        int sx2 = (int) Math.round(49 * sc), sy2 = (int) Math.round(37 * sc);
        Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(img, x, y, x + w, y + h, sx1, sy1, sx2, sy2, null);
        if (old != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old);
    }
}
