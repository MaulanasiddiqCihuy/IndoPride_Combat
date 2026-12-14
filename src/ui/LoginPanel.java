package ui;

import assets.AssetManager;
import assets.Sfx;
import controller.AuthController;
import controller.InputHandler;
import exception.GameException;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import main.Main;
import model.Account;
import model.User;

/**
 * Layar login: wajib masuk dengan akun sebelum bisa ke menu utama.
 * Sisi kiri: karakter yang berganti dengan efek memudar. Sisi kanan: kartu form (logo, nama pengguna,
 * kata sandi, MASUK / DAFTAR / KELUAR).
 */
// ATRIBUSI AI (Claude): tampilan layar login (kartu form, karakter berganti memudar, tombol bergambar) dibuat dengan
//   bantuan AI berdasarkan contoh desain dan aset pemilik proyek. Alur login/daftar (controller + GameException) dari AI
//   pada tahap sebelumnya (syarat 4 dan 7).
public class LoginPanel extends ScreenPanel {
    private final AuthController auth = new AuthController();
    private static final int MAX_LEN = 16;

    // kartu form di sisi kanan
    private static final int CX = 486, CY = 34, CW = 420, CH = 472;
    private static final int FX = CX + 30, FW = CW - 60;
    private static final Rectangle USER_BOX = new Rectangle(FX, 198, FW, 46);
    private static final Rectangle PASS_BOX = new Rectangle(FX, 260, FW, 46);
    private static final Rectangle EYE_BOX = new Rectangle(FX + FW - 44, 260, 44, 46);
    private static final Rectangle LOGIN_BTN = new Rectangle(FX, 340, FW, 52);
    private static final Rectangle REG_BTN = new Rectangle(FX, 402, FW / 2 - 6, 46);
    private static final Rectangle EXIT_BTN = new Rectangle(FX + FW / 2 + 6, 402, FW / 2 - 6, 46);

    // karakter di sisi kiri (urut tampil) dan lamanya (tick, 60 tick = 1 detik)
    private static final String[] HEROES = {"mulyono", "megachan", "fuf4f4", "kang_dm", "mamang_gufron", "paroro", "dr_t1rt4"};
    private static final String[] HERO_NAMES = {"MULYONO", "MEGACHAN", "FUF4F4", "KANG DM", "MAMANG GUFRON", "PARORO", "DR T1RT4"};
    private static final int HERO_TICKS = 10, FADE_TICKS = 5;
    private static final int HERO_H = 470;
    private final Map<String, BufferedImage> scaledCache = new HashMap<>();

    private final StringBuilder user = new StringBuilder();
    private final StringBuilder pass = new StringBuilder();
    private int focus = 0;               // 0 = username, 1 = password
    private int hover = -1;              // 0 = login, 1 = keluar, 2 = daftar, 3 = mata (lihat sandi)
    private boolean showPass;
    private String error = "";
    private int errorTimer = 0;

    public LoginPanel(InputHandler in) {
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);   // agar TAB sampai ke kode (ganti kolom)
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                onKey(e);
            }

            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                if (c < 32 || c == 127) return;          // abaikan tombol kontrol
                StringBuilder sb = focus == 0 ? user : pass;
                if (c == ' ' && focus == 0) return;      // username tanpa spasi
                if (sb.length() < MAX_LEN) sb.append(c);
            }
        });
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                java.awt.geom.Point2D.Double p = toLogical(e.getPoint());
                if (EYE_BOX.contains(p)) {
                    showPass = !showPass;
                    focus = 1;
                } else if (USER_BOX.contains(p)) focus = 0;
                else if (PASS_BOX.contains(p)) focus = 1;
                else if (LOGIN_BTN.contains(p)) submit();
                else if (REG_BTN.contains(p)) register();
                else if (EXIT_BTN.contains(p)) Main.exit();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                java.awt.geom.Point2D.Double p = toLogical(e.getPoint());
                hover = EYE_BOX.contains(p) ? 3 : LOGIN_BTN.contains(p) ? 0 : EXIT_BTN.contains(p) ? 1 : REG_BTN.contains(p) ? 2 : -1;
                boolean hand = hover >= 0 || USER_BOX.contains(p) || PASS_BOX.contains(p);
                setCursor(java.awt.Cursor.getPredefinedCursor(hand ? java.awt.Cursor.HAND_CURSOR : java.awt.Cursor.DEFAULT_CURSOR));
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    private void onKey(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_BACK_SPACE: {
                StringBuilder sb = focus == 0 ? user : pass;
                if (sb.length() > 0) sb.setLength(sb.length() - 1);
                break;
            }
            case KeyEvent.VK_TAB:
            case KeyEvent.VK_DOWN:
                focus = (focus + 1) % 2;
                break;
            case KeyEvent.VK_UP:
                focus = (focus + 1) % 2;
                break;
            case KeyEvent.VK_ENTER:
                if (focus == 0) focus = 1;
                else submit();
                break;
            default:
                break;
        }
    }

    private void submit() {
        try {
            User u = auth.login(user.toString(), pass.toString());
            Account.signIn(u);
            error = "";
            Main.showLoading();
        } catch (GameException e) {                 // salah isian / database mati: tampilkan pesan, aplikasi tetap jalan
            pass.setLength(0);
            focus = 1;
            fail(e.getMessage());
        }
    }

    /** Buat akun pemain baru dari isian username & password, lalu langsung masuk. */
    private void register() {
        if (user.length() == 0 || pass.length() == 0) {
            fail("ISI USERNAME DAN PASSWORD UNTUK DAFTAR");
            return;
        }
        try {
            auth.register(user.toString(), pass.toString());
        } catch (GameException e) {
            fail(e.getMessage());
            return;
        }
        submit();
    }

    private void fail(String msg) {
        error = msg;
        errorTimer = 300;
    }

    @Override
    public void onShow() {
        super.onShow();
        user.setLength(0);
        pass.setLength(0);
        focus = 0;
        error = "";
        errorTimer = 0;
        javax.swing.SwingUtilities.invokeLater(this::requestFocusInWindow);
        Sfx.track("music_login");
    }

    @Override
    public void onHide() {
        super.onHide();
        Sfx.track(null);
    }

    @Override
    protected void update() {
        if (errorTimer > 0 && --errorTimer == 0) error = "";
        if (!hasFocus()) requestFocusInWindow();
    }

    @Override
    protected void draw(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        BufferedImage bg = AssetManager.image("/assets/ui/login_bg.jpg");
        if (bg != null) g.drawImage(bg, 0, 0, W, H, null);
        else UI.arcadeBackground(g, tick);

        heroes(g);
        card(g);
    }

    // ------------------------------------------------------------------ karakter berganti (memudar)
    private BufferedImage hero(String id) {
        return scaledCache.computeIfAbsent(id, k -> {
            BufferedImage src = AssetManager.image("/assets/ui/login/" + k + ".png");
            if (src == null) return null;
            int h = HERO_H, w = Math.max(1, (int) Math.round(src.getWidth() * h / (double) src.getHeight()));
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D og = out.createGraphics();
            og.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            og.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            og.drawImage(src, 0, 0, w, h, null);
            og.dispose();
            return out;
        });
    }

    private void heroes(Graphics2D g) {
        int n = HEROES.length;
        int idx = (int) ((tick / HERO_TICKS) % n);
        int t = (int) (tick % HERO_TICKS);
        float outA = 1f, inA = 0f;
        if (t >= HERO_TICKS - FADE_TICKS) {             // akhir giliran: karakter lama memudar, karakter baru muncul
            inA = (t - (HERO_TICKS - FADE_TICKS)) / (float) FADE_TICKS;
            outA = 1f - inA;
        }
        if (tick < FADE_TICKS) outA = tick / (float) FADE_TICKS;    // karakter pertama muncul perlahan
        drawHero(g, HEROES[idx], HERO_NAMES[idx], outA);
        if (inA > 0f) drawHero(g, HEROES[(idx + 1) % n], HERO_NAMES[(idx + 1) % n], inA);
    }

    private void drawHero(Graphics2D g, String id, String name, float alpha) {
        BufferedImage im = hero(id);
        if (im == null || alpha <= 0.01f) return;
        java.awt.Composite oc = g.getComposite();
        double bob = Math.sin(tick * 0.04) * 4;
        int cx = 232;
        int x = cx - im.getWidth() / 2, y = (int) (H - 38 - im.getHeight() + bob);
        g.setComposite(AlphaComposite.SrcOver.derive(Math.min(1f, alpha) * 0.28f));   // bayangan di lantai
        g.setColor(Theme.TEAL_DEEP);
        g.fill(new Ellipse2D.Double(cx - 90, H - 48, 180, 18));
        g.setComposite(AlphaComposite.SrcOver.derive(Math.min(1f, alpha)));
        g.drawImage(im, x, y, null);
        // papan nama karakter
        g.setFont(UI.kenia(26));
        int tw = g.getFontMetrics().stringWidth(name);
        int ny = H - 12;
        UI.outlineText(g, name, cx - tw / 2, ny, Theme.WHITE, Theme.TEAL_DEEP, 2);
        g.setComposite(oc);
    }

    // ------------------------------------------------------------------ kartu form
    private void card(Graphics2D g) {
        RoundRectangle2D.Double rr = new RoundRectangle2D.Double(CX, CY, CW, CH, 32, 32);
        g.setColor(new Color(0, 40, 42, 40));
        g.fill(new RoundRectangle2D.Double(CX + 4, CY + 8, CW, CH, 32, 32));
        g.setColor(new Color(255, 255, 255, 232));
        g.fill(rr);
        g.setColor(new Color(255, 255, 255, 230));
        g.setStroke(new BasicStroke(2.5f));
        g.draw(rr);
        g.setStroke(new BasicStroke(1f));

        BufferedImage logo = AssetManager.image("/assets/ui/logo.png");
        if (logo != null) {
            int lw = 300, lh = (int) Math.round(logo.getHeight() * lw / (double) logo.getWidth());
            UI.drawSmooth(g, logo, CX + CW / 2.0 - lw / 2.0, CY + 18, lw, lh);
        }
        g.setFont(UI.font(12));
        g.setColor(new Color(60, 78, 80));
        UI.centerText(g, "Masuk untuk melanjutkan pertarungan", CX + CW / 2, 168);

        field(g, USER_BOX, "Nama pengguna", user.toString(), false, focus == 0, 0);
        field(g, PASS_BOX, "Kata sandi", pass.toString(), !showPass, focus == 1, 1);

        if (!error.isEmpty()) {
            int a = Math.min(255, errorTimer * 6);
            g.setFont(UI.font(12));
            g.setColor(new Color(190, 40, 40, a));
            UI.fitCenter(g, error, CX + CW / 2, 326, FW, 12);
        }

        UI.imageButton(g, UI.RECT, LOGIN_BTN.x, LOGIN_BTN.y, LOGIN_BTN.width, LOGIN_BTN.height, "MASUK", 26, hover == 0, true);
        UI.imageButton(g, UI.RECT, REG_BTN.x, REG_BTN.y, REG_BTN.width, REG_BTN.height, "DAFTAR", 20, hover == 2, true);
        UI.imageButton(g, UI.RECT, EXIT_BTN.x, EXIT_BTN.y, EXIT_BTN.width, EXIT_BTN.height, "KELUAR", 20, hover == 1, true);

        g.setFont(UI.font(10));
        g.setColor(new Color(90, 108, 110));
        UI.centerText(g, "TAB / PANAH : GANTI KOLOM     ENTER : MASUK     DAFTAR : BUAT AKUN BARU", CX + CW / 2, CY + CH - 16);
    }

    private void field(Graphics2D g, Rectangle r, String placeholder, String value, boolean mask, boolean active, int icon) {
        RoundRectangle2D.Double rr = new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, r.height, r.height);
        g.setColor(new Color(255, 255, 255, 240));
        g.fill(rr);
        g.setColor(active ? Theme.TEAL : new Color(170, 196, 197));
        g.setStroke(new BasicStroke(active ? 3f : 1.6f));
        g.draw(rr);
        g.setStroke(new BasicStroke(1f));
        // ikon di kiri: orang (username) / gembok (password)
        double ix = r.x + 24, iy = r.y + r.height / 2.0;
        g.setColor(active ? Theme.TEAL : new Color(70, 88, 90));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (icon == 0) {
            g.draw(new Ellipse2D.Double(ix - 5, iy - 11, 10, 10));
            Path2D.Double body = new Path2D.Double();
            body.moveTo(ix - 10, iy + 10);
            body.curveTo(ix - 10, iy + 1, ix + 10, iy + 1, ix + 10, iy + 10);
            g.draw(body);
        } else {
            g.draw(new RoundRectangle2D.Double(ix - 9, iy - 2, 18, 13, 4, 4));
            g.draw(new java.awt.geom.Arc2D.Double(ix - 6, iy - 11, 12, 16, 0, 180, java.awt.geom.Arc2D.OPEN));
            g.fill(new Ellipse2D.Double(ix - 1.5, iy + 3, 3, 3));
        }
        g.setStroke(new BasicStroke(1f));
        // isi
        StringBuilder shown = new StringBuilder();
        if (mask) for (int i = 0; i < value.length(); i++) shown.append('\u2022');
        else shown.append(value);
        String text = shown.toString();
        int tx = r.x + 52, ty = r.y + r.height / 2 + 6;
        if (text.isEmpty() && !active) {
            g.setFont(UI.font(14));
            g.setColor(new Color(120, 140, 142));
            g.drawString(model.I18n.t(placeholder), tx, ty);
        } else {
            g.setFont(UI.font(16));
            g.setColor(Theme.INK);
            g.drawString(text, tx, ty);
            if (active && (tick / 30) % 2 == 0) {
                int cx = tx + g.getFontMetrics().stringWidth(text) + 2;
                g.setColor(Theme.TEAL);
                g.fillRect(cx, r.y + 11, 2, r.height - 22);
            }
        }
        // mata (tampilkan / sembunyikan sandi)
        if (icon == 1) {
            double ex = r.x + r.width - 28, ey = r.y + r.height / 2.0;
            g.setColor(hover == 3 ? Theme.TEAL : new Color(70, 88, 90));
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D.Double eye = new Path2D.Double();
            eye.moveTo(ex - 12, ey);
            eye.quadTo(ex, ey - 11, ex + 12, ey);
            eye.quadTo(ex, ey + 11, ex - 12, ey);
            g.draw(eye);
            g.fill(new Ellipse2D.Double(ex - 3.5, ey - 3.5, 7, 7));
            if (!showPass) g.draw(new java.awt.geom.Line2D.Double(ex - 11, ey + 9, ex + 11, ey - 9));
            g.setStroke(new BasicStroke(1f));
        }
    }
}
