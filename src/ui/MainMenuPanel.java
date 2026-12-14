package ui;

import assets.AssetManager;
import assets.FighterRenderer;
import assets.FrameAnimation;
import controller.InputHandler;
import entity.Fighter;
import game.Ambient;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;
import main.Main;
import model.Account;
import model.Adventure;
import model.CharacterData;
import model.GameMode;
import model.Progress;

/**
 * Menu utama (lobi) setelah login:
 *  - kiri atas  : profil (foto, nama, level + bar EXP)  -> halaman profil
 *  - kanan atas : papan skor, pengaturan
 *  - tengah     : pulau pilihan mode yang bisa digeser: VS Computer, 1 vs 1, Mode Latihan, Petualangan
 *  - kiri bawah : karakter yang digunakan (siluet "?" bila belum memilih) + namanya -> galeri karakter
 *  - kanan bawah: tombol MAIN untuk mode yang sedang di tengah
 *  - setelah login: popup iklan acara yang bisa ditutup dengan tombol X
 * Latar: animasi GIF (frame di assets/ui/bg_lobby), awan dan daun beterbangan dari aset pemilik proyek.
 */
// ATRIBUSI AI (Claude): seluruh kelas ini (lobi: profil, karosel 4 mode, karakter, tombol bergambar, latar animasi,
//   popup iklan) dirancang dan ditulis dengan bantuan AI berdasarkan wireframe dan aset pemilik proyek.
public class MainMenuPanel extends ScreenPanel {
    // ---- mode permainan (urutan = urutan di karosel)
    private static final String[] MODE_NAME = {"VS COMPUTER", "1 VS 1", "MODE LATIHAN", "MODE PETUALANGAN"};
    private static final String[] MODE_SUB = {"Lawan komputer, pilih tingkat kesulitan", "Dua pemain di satu komputer",
        "Latih skill tanpa batas", "Jelajahi pulau dan kalahkan bos tikus"};
    private static final String[] MODE_IMG = {"vscpu", "1v1", "latihan", "petualangan"};
    private static final int M_VSCPU = 0, M_1V1 = 1, M_TRAIN = 2, M_ADV = 3;
    private static int mode = M_ADV;                    // dipertahankan selama aplikasi berjalan

    // ---- area klik (koordinat logis 960 x 540)
    private static final Rectangle2D PROFILE_R = new Rectangle2D.Double(12, 12, 232, 64);
    private static final Rectangle2D SCORE_R = new Rectangle2D.Double(790, 12, 66, 66);
    private static final Rectangle2D SET_R = new Rectangle2D.Double(868, 12, 66, 66);
    private static final Rectangle2D HERO_R = new Rectangle2D.Double(8, 338, 192, 202);
    private static final Rectangle2D NAME_R = new Rectangle2D.Double(206, 462, 236, 64);
    private static final Rectangle2D PREV_R = new Rectangle2D.Double(40, 190, 80, 110);
    private static final Rectangle2D NEXT_R = new Rectangle2D.Double(840, 190, 80, 110);
    private static final Rectangle2D PLAY_R = new Rectangle2D.Double(690, 456, 256, 64);

    private final InputHandler in;
    private final BufferedImage[] modeImg = new BufferedImage[4];
    private final List<CharacterData> roster = CharacterData.roster();
    private final Fighter[] fighters = new Fighter[roster.size()];
    private final BufferedImage silhouette;
    private final FrameAnimation bgAnim = new FrameAnimation("/assets/ui/bg_lobby");

    private int sel = mode;
    private double pos = mode;
    private Point2D.Double mouse = new Point2D.Double(-1, -1);
    private String toast = "";
    private int toastTimer;
    private int advMap;                 // peta Petualangan yang dibuka saat MAIN (peta terbaru yang sedang dikerjakan)

    // ---- popup iklan acara
    private BufferedImage adImg;
    private boolean adPending, adOpen;
    private double adAnim;

    public MainMenuPanel(InputHandler in) {
        this.in = in;
        for (int i = 0; i < roster.size(); i++) fighters[i] = new Fighter(roster.get(i), 0, true);
        silhouette = AssetManager.image("/assets/ui/silhouette.png");
        for (int i = 0; i < 4; i++) modeImg[i] = AssetManager.image("/assets/ui/mode/" + MODE_IMG[i] + ".png");
        adImg = AssetManager.image("/assets/ui/ad_event.png");

        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                mouse = toLogical(e.getPoint());
                setCursor(Cursor.getPredefinedCursor(hot(mouse) ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }

            @Override
            public void mousePressed(MouseEvent e) {
                onPress(toLogical(e.getPoint()));
            }

            @Override
            public void mouseWheelMoved(java.awt.event.MouseWheelEvent e) {
                if (!adOpen) move(e.getWheelRotation() > 0 ? 1 : -1);
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
        addMouseWheelListener(ma);
    }

    // ------------------------------------------------------------------ siklus layar
    /** Dipanggil setelah login: popup iklan akan tampil saat lobi dibuka. */
    public void showAdOnNextShow() {
        adPending = true;
    }

    @Override
    public void onShow() {
        super.onShow();
        toastTimer = 0;
        advMap = frontierMap();
        sel = mode;
        pos = mode;
        bgAnim.restart();
        adOpen = adPending && adImg != null;
        adPending = false;
        adAnim = 0;
    }

    /** Peta terbuka pertama yang belum tamat (atau peta terbuka terakhir). Peta "next season" dilewati. */
    private int frontierMap() {
        List<Adventure.MapDef> maps = Adventure.maps();
        int last = 0;
        for (int i = 0; i < maps.size(); i++) {
            if (maps.get(i).comingSoon || !Progress.isMapOpen(i)) continue;
            last = i;
            if (Progress.clearedCount(maps.get(i)) < maps.get(i).chapters.size()) return i;
        }
        return last;
    }

    private void move(int d) {
        sel = ((sel + d) % 4 + 4) % 4;
        mode = sel;
    }

    private void toast(String s) {
        toast = s;
        toastTimer = 120;
    }

    // ------------------------------------------------------------------ aksi
    private void play() {
        switch (sel) {
            case M_ADV:
                Main.showAdventure(advMap);
                break;
            case M_1V1:
                Main.openSelect(GameMode.LOCAL);
                break;
            case M_VSCPU:
                Main.openDifficulty();
                break;
            default:
                Main.openSelect(GameMode.TRAIN);
        }
    }

    private void closeAd() {
        adOpen = false;
    }

    /** Kotak gambar iklan di layar. */
    private Rectangle2D.Double adRect() {
        double w = 800, h = adImg == null ? 350 : w * adImg.getHeight() / adImg.getWidth();
        double sc = 0.86 + 0.14 * Math.min(1, adAnim);
        w *= sc;
        h *= sc;
        return new Rectangle2D.Double((W - w) / 2, (H - h) / 2 - 8, w, h);
    }

    private Point2D.Double adCloseCenter() {
        Rectangle2D.Double r = adRect();
        return new Point2D.Double(r.x + r.width - 40, r.y + 44);
    }

    private void onPress(Point2D.Double p) {
        if (adOpen) {
            Point2D.Double c = adCloseCenter();
            if (p.distance(c) <= 22 || !adRect().contains(p)) closeAd();     // X atau klik di luar gambar
            return;
        }
        if (PROFILE_R.contains(p)) Main.showProfile();
        else if (SCORE_R.contains(p)) Main.showScoreboard();
        else if (SET_R.contains(p)) Main.showSettings();
        else if (HERO_R.contains(p) || NAME_R.contains(p)) Main.showGallery();
        else if (PLAY_R.contains(p)) play();
        else if (PREV_R.contains(p)) move(-1);
        else if (NEXT_R.contains(p)) move(1);
        else {
            for (int d = -1; d <= 1; d++) {
                if (!modeRect(wrap(sel + d), d).contains(p)) continue;
                if (d == 0) play();
                else move(d);
                return;
            }
        }
    }

    private boolean hot(Point2D.Double p) {
        if (adOpen) return p.distance(adCloseCenter()) <= 22;
        return PROFILE_R.contains(p) || SCORE_R.contains(p) || SET_R.contains(p) || HERO_R.contains(p) || NAME_R.contains(p)
                || PLAY_R.contains(p) || PREV_R.contains(p) || NEXT_R.contains(p)
                || modeRect(sel, 0).contains(p) || modeRect(wrap(sel - 1), -1).contains(p) || modeRect(wrap(sel + 1), 1).contains(p);
    }

    @Override
    protected void update() {
        if (toastTimer > 0) toastTimer--;
        // posisi karosel mengikuti sel lewat jalur terpendek (melingkar)
        double diff = sel - pos;
        if (diff > 2) diff -= 4;
        if (diff < -2) diff += 4;
        pos += diff * 0.18;
        pos = ((pos % 4) + 4) % 4;
        if (Math.abs(diff) < 0.002) pos = sel;
        if (adOpen) adAnim = Math.min(1, adAnim + 0.5);
        

        // ATRIBUSI AI (Claude): tombol mute di lobi.
        if (in.wasPressed(KeyEvent.VK_F9)) assets.Sfx.toggleMute();   // mute / unmute musik lobi
        boolean ok = in.wasPressed(KeyEvent.VK_ENTER, KeyEvent.VK_F, KeyEvent.VK_SPACE);
        if (adOpen) {
            if (ok || in.wasPressed(KeyEvent.VK_ESCAPE)) closeAd();
            return;
        }
        if (in.wasPressed(KeyEvent.VK_A, KeyEvent.VK_LEFT)) move(-1);
        if (in.wasPressed(KeyEvent.VK_D, KeyEvent.VK_RIGHT)) move(1);
        if (ok) play();
        if (in.wasPressed(KeyEvent.VK_P)) Main.showProfile();
        if (in.wasPressed(KeyEvent.VK_C)) Main.showGallery();
        if (in.wasPressed(KeyEvent.VK_L)) Main.logout();
    }

    // ------------------------------------------------------------------ geometri karosel
    private static int wrap(int i) {
        return ((i % 4) + 4) % 4;
    }

    /** Ukuran gambar pulau mode ke-i pada skala k (kotak muat 410 x 270 pada skala 1). */
    private double[] modeSize(int i, double k) {
        BufferedImage im = modeImg[i];
        double iw = im == null ? 400 : im.getWidth(), ih = im == null ? 260 : im.getHeight();
        double fit = Math.min(410 / iw, 270 / ih) * k;
        return new double[]{iw * fit, ih * fit};
    }

    /** Kotak klik mode ke-i pada selisih d dari yang terpilih (0 = tengah, +-1 = samping). */
    private Rectangle2D.Double modeRect(int i, int d) {
        double k = d == 0 ? 1.0 : 0.55;
        double[] sz = modeSize(i, k);
        double cx = 480 + d * 270, cy = d == 0 ? 230 : 300;
        return new Rectangle2D.Double(cx - sz[0] / 2, cy - sz[1] / 2, sz[0], sz[1]);
    }

    // ------------------------------------------------------------------ gambar
    @Override
    protected void draw(Graphics2D g) {
        BufferedImage bg = bgAnim.frame();
        if (bg != null) g.drawImage(bg, 0, 0, W, H, null);
        else UI.arcadeBackground(g, tick);
        Ambient.back(g, tick, 0, W, H);
        carousel(g);
        Ambient.front(g, tick, 0, W, H);
        arrows(g);
        profile(g);
        iconButton(g, SCORE_R, 0);
        iconButton(g, SET_R, 1);
        hero(g);
        playButton(g);

        g.setFont(UI.font(11));
        UI.outlineCenter(g, model.I18n.t("A / D : GESER MODE     ENTER : MAIN     C : KARAKTER     L : KELUAR AKUN     F9 : MUTE"),
                480, 534, Color.WHITE, new Color(3, 40, 42), 1);
        if (toastTimer > 0) toastBox(g);
        if (adOpen) adPopup(g);
    }

    // ---- karosel mode
    private void carousel(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        Integer[] order = {0, 1, 2, 3};
        java.util.Arrays.sort(order, (a, b) -> Double.compare(cdist(b), cdist(a)));    // terjauh digambar dulu
        for (int i : order) {
            double d = signedDist(i);
            double ad = Math.abs(d);
            if (ad > 1.6) continue;
            double t = Math.min(1, ad);
            double k = 1.0 - 0.45 * t;
            double cx = 480 + d * 270 + (ad > 1 ? Math.signum(d) * (ad - 1) * 90 : 0);
            double cy = 230 + 70 * t + Math.sin(tick * 0.03 + i * 1.7) * (5 - 2.5 * t);
            float alpha = (float) (ad <= 1 ? 1.0 : Math.max(0, 1 - (ad - 1) / 0.6));
            if (alpha <= 0.01f) continue;
            double[] sz = modeSize(i, k);
            BufferedImage im = modeImg[i];
            java.awt.Composite oc = g.getComposite();
            g.setComposite(AlphaComposite.SrcOver.derive(alpha));
            g.setColor(new Color(2, 30, 32, (int) (80 * alpha)));                       // bayangan di bawah pulau
            g.fill(new Ellipse2D.Double(cx - sz[0] * 0.30, cy + sz[1] * 0.44, sz[0] * 0.60, sz[1] * 0.08));
            if (im != null) UI.drawSmooth(g, im, cx - sz[0] / 2, cy - sz[1] / 2, sz[0], sz[1]);
            if (ad < 0.5) modeLabel(g, i, cx, cy + sz[1] / 2 + 6, 1 - ad * 2);
            else {
                g.setFont(UI.font(13));
                UI.outlineCenter(g, MODE_NAME[i], (int) cx, (int) (cy + sz[1] / 2 + 22), Color.WHITE, new Color(3, 40, 42), 1);
            }
            g.setComposite(oc);
        }
    }

    private double signedDist(int i) {
        double d = i - pos;
        if (d > 2) d -= 4;
        if (d < -2) d += 4;
        return d;
    }

    private double cdist(int i) {
        return Math.abs(signedDist(i));
    }

    private void modeLabel(Graphics2D g, int i, double cx, double top, double a) {
        java.awt.Composite oc = g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive((float) Math.max(0, Math.min(1, a))));
        UI.imageButton(g, UI.RECT, cx - 170, top, 340, 70, "", 20, false, true);
        String name = MODE_NAME[i];
        g.setFont(UI.hasDigits(name) ? new java.awt.Font("Arial Black", java.awt.Font.BOLD, 22) : UI.kenia(26));
        UI.outlineCenter(g, name, (int) cx, (int) top + 33, Color.WHITE, new Color(3, 40, 42), 2);
        g.setFont(UI.font(11));
        g.setColor(new Color(224, 246, 246));
        UI.fitCenter(g, MODE_SUB[i], (int) cx, (int) top + 54, 290, 11);
        g.setComposite(oc);
    }

    private void arrows(Graphics2D g) {
        chevron(g, PREV_R, true);
        chevron(g, NEXT_R, false);
    }

    private void chevron(Graphics2D g, Rectangle2D r, boolean left) {
        boolean h = r.contains(mouse) && !adOpen;
        double cx = r.getCenterX(), cy = r.getCenterY();
        double s = left ? -1 : 1;
        double nudge = h ? s * 4 : 0;
        g.setStroke(new BasicStroke(13f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        for (int pass = 0; pass < 2; pass++) {
            double off = pass == 0 ? 3 : 0;
            g.setColor(pass == 0 ? new Color(0, 30, 32, 90) : (h ? Theme.TEAL_LT : Color.WHITE));
            for (int k = 0; k < 2; k++) {
                Path2D.Double p = new Path2D.Double();
                double x0 = cx + s * (-10 + k * 26) + nudge + off;
                p.moveTo(x0 - s * 17, cy - 40 + off);
                p.lineTo(x0 + s * 17, cy + off);
                p.lineTo(x0 - s * 17, cy + 40 + off);
                g.draw(p);
            }
        }
        g.setStroke(new BasicStroke(1f));
    }

    // ---- kiri atas: profil (tombol persegi panjang bergambar)
    private void profile(Graphics2D g) {
        boolean h = PROFILE_R.contains(mouse) && !adOpen;
        UI.imageButton(g, UI.RECT, PROFILE_R.getX(), PROFILE_R.getY(), PROFILE_R.getWidth(), PROFILE_R.getHeight(), "", 14, h, true);
        Color ink = h ? Theme.TEAL_DEEP : Theme.WHITE;
        int ax = 26, ay = 22, as = 44;
        BufferedImage av = Account.avatar();
        Shape oc = g.getClip();
        g.setClip(new Ellipse2D.Double(ax, ay, as, as));
        if (av != null) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(av, ax, ay, as, as, null);
        } else {
            g.setColor(Theme.TEAL_DK);
            g.fillRect(ax, ay, as, as);
            g.setColor(Color.WHITE);
            g.setFont(UI.font(20));
            String n = Account.shownName();
            String ini = n == null || n.isEmpty() ? "?" : n.substring(0, 1).toUpperCase();
            g.drawString(ini, ax + (as - g.getFontMetrics().stringWidth(ini)) / 2, ay + 30);
        }
        g.setClip(oc);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2.5f));
        g.draw(new Ellipse2D.Double(ax, ay, as, as));
        g.setStroke(new BasicStroke(1f));

        String name = Account.shownName() + (Account.isDeveloper() ? " [DEV]" : "");
        g.setFont(UI.font(15));
        g.setColor(ink);
        UI.fitLeft(g, name, 82, 40, 130, 15);
        int lv = Progress.level();
        g.setFont(UI.font(12));
        g.drawString("LV." + lv, 82, 60);
        int bx = 82 + g.getFontMetrics().stringWidth("LV." + lv) + 6;
        int bw = (int) (PROFILE_R.getX() + PROFILE_R.getWidth() - 24 - bx);
        double f = Progress.expInLevel() / (double) Progress.expToNext(lv);
        g.setColor(h ? new Color(31, 137, 139, 90) : new Color(3, 40, 42, 150));
        g.fill(new RoundRectangle2D.Double(bx, 52, bw, 7, 7, 7));
        g.setColor(h ? Theme.TEAL : Theme.TEAL_LT);
        g.fill(new RoundRectangle2D.Double(bx, 52, Math.max(7, bw * f), 7, 7, 7));
    }

    // ---- kanan atas: tombol persegi kecil bergambar + ikon
    private void iconButton(Graphics2D g, Rectangle2D r, int kind) {
        boolean h = r.contains(mouse) && !adOpen;
        UI.imageButton(g, UI.SQUARE, r.getX(), r.getY(), r.getWidth(), r.getHeight(), "", 14, h, true);
        double cx = r.getCenterX(), cy = r.getCenterY() + 1;
        g.setColor(h ? Theme.TEAL_DEEP : Theme.WHITE);
        if (kind == 0) {            // ikon peringkat (tiga batang)
            g.fill(new RoundRectangle2D.Double(cx - 17, cy - 1, 9, 19, 3, 3));
            g.fill(new RoundRectangle2D.Double(cx - 4.5, cy - 17, 9, 35, 3, 3));
            g.fill(new RoundRectangle2D.Double(cx + 8, cy - 9, 9, 27, 3, 3));
        } else {                    // ikon gir
            Area gear = new Area(new Ellipse2D.Double(cx - 13, cy - 13, 26, 26));
            for (int k = 0; k < 8; k++) {
                AffineTransform at = AffineTransform.getRotateInstance(Math.PI * k / 4 + (h ? tick * 0.02 : 0), cx, cy);
                gear.add(new Area(at.createTransformedShape(new RoundRectangle2D.Double(cx - 4.5, cy - 19, 9, 38, 3, 3))));
            }
            gear.subtract(new Area(new Ellipse2D.Double(cx - 7, cy - 7, 14, 14)));
            g.fill(gear);
        }
    }

    // ---- kiri bawah: karakter yang digunakan
    private void hero(Graphics2D g) {
        CharacterData hd = Progress.equippedHero();
        boolean h = (HERO_R.contains(mouse) || NAME_R.contains(mouse)) && !adOpen;
        g.setColor(new Color(2, 30, 32, 70));                       // bayangan alas
        g.fill(new Ellipse2D.Double(24, 508, 160, 22));
        if (hd == null) {
            if (silhouette != null) {
                java.awt.Composite oc = g.getComposite();
                g.setComposite(AlphaComposite.SrcOver.derive(h ? 1f : 0.92f));
                g.drawImage(silhouette, 8, 342, 190, 198, null);
                g.setComposite(oc);
            }
        } else {
            int idx = -1;
            for (int i = 0; i < roster.size(); i++) if (roster.get(i).id().equals(hd.id())) idx = i;
            Shape oc = g.getClip();
            g.clipRect(0, 330, 210, 210);
            if (idx >= 0) FighterRenderer.drawScaled(g, fighters[idx], tick, 114, 524, 1.6);   // animasi idle
            g.setClip(oc);
        }
        UI.imageButton(g, UI.RECT, NAME_R.getX(), NAME_R.getY(), NAME_R.getWidth(), NAME_R.getHeight(),
                hd == null ? "PILIH KARAKTER" : hd.name.toUpperCase(), 20, h, true);
    }

    // ---- kanan bawah: tombol MAIN (jajar genjang bergambar)
    private void playButton(Graphics2D g) {
        boolean h = PLAY_R.contains(mouse) && !adOpen;
        UI.imageButton(g, UI.PARA, PLAY_R.getX(), PLAY_R.getY(), PLAY_R.getWidth(), PLAY_R.getHeight(), "", 20, h, true);
        double cx = PLAY_R.getCenterX() + 2;
        Color fill = h ? Theme.TEAL_DEEP : Theme.WHITE;
        String name = MODE_NAME[sel];
        g.setFont(UI.hasDigits(name) ? new java.awt.Font("Arial Black", java.awt.Font.BOLD, 14) : UI.kenia(17));
        if (h) {
            g.setColor(fill);
            UI.centerText(g, name, (int) cx, (int) PLAY_R.getY() + 29);
        } else {
            UI.outlineCenter(g, name, (int) cx, (int) PLAY_R.getY() + 29, fill, new Color(4, 50, 52), 1);
        }
        g.setFont(UI.kenia(22));
        if (h) {
            g.setColor(fill);
            UI.centerText(g, "MAIN", (int) cx, (int) PLAY_R.getY() + 53);
        } else {
            UI.outlineCenter(g, "MAIN", (int) cx, (int) PLAY_R.getY() + 53, fill, new Color(4, 50, 52), 1);
        }
    }

    private void toastBox(Graphics2D g) {
        g.setFont(UI.font(13));
        String t = model.I18n.t(toast);
        int w = g.getFontMetrics().stringWidth(t) + 40;
        int x = 480 - w / 2, y = 98;
        float a = Math.min(1f, toastTimer / 20f);
        java.awt.Composite oc = g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive(a));
        g.setColor(new Color(3, 40, 42, 235));
        g.fillRoundRect(x, y, w, 32, 18, 18);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x, y, w, 32, 18, 18);
        g.setStroke(new BasicStroke(1f));
        g.drawString(t, x + 20, y + 21);
        g.setComposite(oc);
    }

    // ---- popup iklan acara
    private void adPopup(Graphics2D g) {
        float a = (float) Math.min(1.0, adAnim);
        java.awt.Composite oc = g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive(a * 0.62f));
        g.setColor(new Color(2, 20, 22));
        g.fillRect(0, 0, W, H);
        g.setComposite(AlphaComposite.SrcOver.derive(a));
        Rectangle2D.Double r = adRect();
        UI.drawSmooth(g, adImg, r.x, r.y, r.width, r.height);
        // tombol X di pojok kanan atas gambar
        Point2D.Double c = adCloseCenter();
        boolean h = mouse.distance(c) <= 22;
        g.setColor(new Color(0, 0, 0, 80));
        g.fill(new Ellipse2D.Double(c.x - 19, c.y - 15, 38, 38));
        g.setColor(h ? Color.WHITE : Theme.TEAL);
        g.fill(new Ellipse2D.Double(c.x - 20, c.y - 20, 40, 40));
        g.setColor(h ? Theme.TEAL : Color.WHITE);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Ellipse2D.Double(c.x - 20, c.y - 20, 40, 40));
        g.draw(new Line2D.Double(c.x - 8, c.y - 8, c.x + 8, c.y + 8));
        g.draw(new Line2D.Double(c.x - 8, c.y + 8, c.x + 8, c.y - 8));
        g.setStroke(new BasicStroke(1f));
        g.setFont(UI.font(11));
        UI.outlineCenter(g, model.I18n.t("KLIK X / ENTER / ESC UNTUK MENUTUP"), W / 2, (int) (r.y + r.height + 26),
                Color.WHITE, new Color(3, 40, 42), 1);
        g.setComposite(oc);
    }

    // ------------------------------------------------------------------ ikon
    static void lockIcon(Graphics2D g, double cx, double cy, double s, Color c, Color hole) {
        g.setColor(c);
        g.fill(new RoundRectangle2D.Double(cx - 0.36 * s, cy - 0.06 * s, 0.72 * s, 0.56 * s, 0.12 * s, 0.12 * s));
        java.awt.Stroke os = g.getStroke();
        g.setStroke(new BasicStroke((float) (0.12 * s), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(cx - 0.22 * s, cy - 0.46 * s, 0.44 * s, 0.8 * s, 0, 180, Arc2D.OPEN));
        g.setStroke(os);
        g.setColor(hole);
        g.fill(new Ellipse2D.Double(cx - 0.07 * s, cy + 0.09 * s, 0.14 * s, 0.14 * s));
        g.fill(new Rectangle2D.Double(cx - 0.035 * s, cy + 0.17 * s, 0.07 * s, 0.17 * s));
    }

}
