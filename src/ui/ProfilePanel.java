package ui;

import controller.InputHandler;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import controller.ProfileController;
import exception.DatabaseException;
import exception.GameException;
import main.Main;
import model.Account;
import model.User;

/** Profil pemain (CRUD): lihat, ubah nama/bio/foto/password, hapus akun. */
// ATRIBUSI AI (Claude): pemanggilan database diganti lewat controller + penanganan GameException dibuat dengan bantuan AI
//   (syarat 4 dan 7); tampilan/logika lain tidak diubah.
public class ProfilePanel extends ScreenPanel {
    private final ProfileController ctrl = new ProfileController();
    private final InputHandler in;
    private static final String[] BTN = {"UBAH NAMA", "UBAH BIO", "GANTI FOTO", "GANTI PASSWORD", "HAPUS AKUN", "KELUAR AKUN", "KEMBALI"};
    private final Rectangle[] R = new Rectangle[BTN.length];
    private int sel = 0;
    private int[] stats = new int[3];
    private String toast = "";
    private int toastTimer = 0;

    public ProfilePanel(InputHandler in) {
        this.in = in;
        for (int i = 0; i < R.length; i++) R[i] = new Rectangle(560, 150 + i * 52, 340, 42);
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                Point2D.Double p = toLogical(e.getPoint());
                for (int i = 0; i < R.length; i++) if (R[i].contains(p)) {
                    sel = i;
                    act();
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                Point2D.Double p = toLogical(e.getPoint());
                boolean hand = false;
                for (int i = 0; i < R.length; i++) if (R[i].contains(p)) {
                    sel = i;
                    hand = true;
                }
                setCursor(java.awt.Cursor.getPredefinedCursor(hand ? java.awt.Cursor.HAND_CURSOR : java.awt.Cursor.DEFAULT_CURSOR));
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    @Override
    public void onShow() {
        super.onShow();
        stats = new int[3];
        try {
            ctrl.refresh();
            stats = ctrl.stats(Account.id());
        } catch (DatabaseException e) {
            say(e.getMessage());
        }
        sel = 0;
    }

    private void say(String t) {
        toast = t;
        toastTimer = 240;
    }

    private void after() {
        in.clearAll();
        reloadAccount();
    }

    /** Memuat ulang akun dari database; bila gagal, pesan ditampilkan dan data lama dipakai. */
    private void reloadAccount() {
        try {
            ctrl.refresh();
        } catch (DatabaseException e) {
            say(e.getMessage());
        }
    }

    /** Pekerjaan ke database yang bisa gagal dengan pesan yang dapat dibaca pemain. */
    private interface DbAction {
        void run() throws GameException;
    }

    private void tryDo(DbAction a, String okMessage) {
        try {
            a.run();
            say(okMessage);
        } catch (GameException e) {
            say(e.getMessage());
        }
        reloadAccount();
    }

    private void act() {
        User u = Account.user();
        if (u == null) return;
        switch (sel) {
            case 0: {
                String v = JOptionPane.showInputDialog(this, "Nama tampil (maks 40 huruf):", u.shownName());
                after();
                if (v != null && !v.trim().isEmpty()) {
                    tryDo(() -> ctrl.rename(u.id, cut(v.trim(), 40), u.bio), "NAMA DIPERBARUI");
                }
                break;
            }
            case 1: {
                String v = JOptionPane.showInputDialog(this, "Bio singkat (maks 120 huruf):", u.bio == null ? "" : u.bio);
                after();
                if (v != null) {
                    tryDo(() -> ctrl.rename(u.id, u.displayName, cut(v.trim(), 120)), "BIO DIPERBARUI");
                }
                break;
            }
            case 2:
                choosePhoto(u);
                break;
            case 3: {
                String v = JOptionPane.showInputDialog(this, "Password baru (minimal 3 karakter):");
                after();
                if (v != null) tryDo(() -> ctrl.changePassword(u.id, v), "PASSWORD DIGANTI");
                break;
            }
            case 4:
                int r = JOptionPane.showConfirmDialog(this, "Hapus akun \"" + u.username + "\" beserta semua skornya?\nTindakan ini tidak bisa dibatalkan.",
                        "Hapus akun", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                after();
                if (r == JOptionPane.YES_OPTION) {
                    try {
                        ctrl.deleteAccount(u);
                        Main.logout();
                    } catch (GameException e) {
                        say(e.getMessage());
                    }
                }
                break;
            case 5:
                Main.logout();
                break;
            default:
                Main.showMenu();
        }
    }

    private static String cut(String s, int n) {
        return s.length() > n ? s.substring(0, n) : s;
    }

    private void choosePhoto(User u) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Pilih foto profil");
        fc.setFileFilter(new FileNameExtensionFilter("Gambar (png, jpg, gif)", "png", "jpg", "jpeg", "gif"));
        int r = fc.showOpenDialog(this);
        after();
        if (r != JFileChooser.APPROVE_OPTION) return;
        try {
            File f = fc.getSelectedFile();
            BufferedImage src = ImageIO.read(f);
            if (src == null) {
                say("FILE BUKAN GAMBAR");
                return;
            }
            int side = Math.min(src.getWidth(), src.getHeight());
            BufferedImage crop = src.getSubimage((src.getWidth() - side) / 2, (src.getHeight() - side) / 2, side, side);
            BufferedImage out = new BufferedImage(160, 160, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(crop, 0, 0, 160, 160, null);
            g.dispose();
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            ImageIO.write(out, "png", bo);
            byte[] png = bo.toByteArray();
            tryDo(() -> ctrl.changeAvatar(u.id, png), "FOTO DIPERBARUI");
        } catch (IOException e) {
            say("GAGAL MEMBACA GAMBAR");
        }
    }

    @Override
    protected void update() {
        if (toastTimer > 0) toastTimer--;
        if (in.wasPressed(KeyEvent.VK_ESCAPE)) Main.showMenu();
        else if (in.wasPressed(KeyEvent.VK_W, KeyEvent.VK_UP)) sel = (sel + BTN.length - 1) % BTN.length;
        else if (in.wasPressed(KeyEvent.VK_S, KeyEvent.VK_DOWN)) sel = (sel + 1) % BTN.length;
        else if (in.wasPressed(KeyEvent.VK_ENTER, KeyEvent.VK_F, KeyEvent.VK_SPACE)) act();
    }

    @Override
    protected void draw(Graphics2D g) {
        UI.arcadeBackground(g, tick);
        g.setFont(UI.font(40));
        UI.fitOutlineCenter(g, "PROFIL", W / 2, 62, 500, 40, new Color(143, 220, 221), new Color(30, 8, 20), 3);
        User u = Account.user();
        if (u == null) return;

        g.setColor(new Color(5, 27, 28, 220));
        g.fillRoundRect(40, 90, 490, 400, 18, 18);
        g.setColor(new Color(226, 246, 246, 150));
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(40, 90, 490, 400, 18, 18);
        g.setStroke(new BasicStroke(1));

        // foto profil
        int ax = 66, ay = 114, as = 150;
        avatar(g, Account.avatar(), u.shownName(), ax, ay, as);
        g.setFont(UI.font(22));
        g.setColor(Color.WHITE);
        UI.fitLeft(g, u.shownName(), 240, 150, 270, 22);
        g.setFont(UI.font(12));
        g.setColor(new Color(160, 170, 210));
        g.drawString("@" + u.username, 240, 172);
        g.setColor(u.isDeveloper() ? new Color(143, 220, 221) : new Color(120, 220, 140));
        g.drawString(u.isDeveloper() ? "DEVELOPER  ·  semua terbuka" : "PEMAIN", 240, 194);
        g.setColor(new Color(160, 170, 210));
        String since = u.created == null ? "" : u.created.length() >= 10 ? u.created.substring(0, 10) : u.created;
        g.drawString("Bergabung: " + since, 240, 216);
        // ATRIBUSI AI (Claude): tampilan level + bar EXP di profil dibuat dengan bantuan AI.
        int lv = model.Progress.level();
        g.setFont(UI.font(13));
        g.setColor(new Color(143, 220, 221));
        g.drawString("LEVEL " + lv, 240, 244);
        double f = model.Progress.expInLevel() / (double) model.Progress.expToNext(lv);
        g.setColor(new Color(15, 67, 69));
        g.fillRoundRect(240, 252, 250, 10, 10, 10);
        g.setColor(new Color(214, 184, 112));
        g.fillRoundRect(240, 252, Math.max(10, (int) (250 * f)), 10, 10, 10);
        g.setFont(UI.font(10));
        g.setColor(new Color(160, 170, 210));
        g.drawString("EXP " + model.Progress.expInLevel() + " / " + model.Progress.expToNext(lv) + "   (dari mode Petualangan)", 240, 278);

        g.setFont(UI.font(13));
        g.setColor(new Color(143, 220, 221));
        g.drawString("BIO", 66, 300);
        g.setFont(UI.font(12));
        g.setColor(Color.WHITE);
        String bio = u.bio == null || u.bio.trim().isEmpty() ? "(belum ada bio)" : u.bio;
        wrap(g, bio, 66, 320, 440, 18, 3);

        g.setFont(UI.font(13));
        g.setColor(new Color(143, 220, 221));
        g.drawString("STATISTIK PERTARUNGAN", 66, 398);
        g.setFont(UI.font(12));
        g.setColor(Color.WHITE);
        g.drawString("Skor terbaik: " + stats[0], 66, 422);
        g.drawString("Babak terjauh: " + stats[1], 66, 442);
        g.drawString("Total main: " + stats[2], 66, 462);

        for (int i = 0; i < R.length; i++) {
            Rectangle r = R[i];
            UI.imageButton(g, UI.RECT, r.x, r.y - 4, r.width, r.height + 8, BTN[i], 20, sel == i, true);
        }
        if (toastTimer > 0) {
            g.setFont(UI.font(13));
            g.setColor(new Color(140, 255, 170, Math.min(255, toastTimer * 6)));
            UI.fitCenter(g, toast, 730, 134, 340, 13);
        }
        g.setFont(UI.font(11));
        g.setColor(new Color(226, 246, 246, 200));
        UI.centerText(g, "W / S : PILIH        ENTER : OK        ESC : MENU", W / 2, 520);
    }

    static void avatar(Graphics2D g, BufferedImage img, String name, int x, int y, int s) {
        Object oh = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        java.awt.Shape old = g.getClip();
        g.setClip(new Ellipse2D.Double(x, y, s, s));
        if (img != null) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(img, x, y, s, s, null);
        } else {
            g.setPaint(new GradientPaint(x, y, new Color(90, 70, 170), x, y + s, new Color(16, 69, 70)));
            g.fillRect(x, y, s, s);
            g.setPaint(null);
            g.setColor(Color.WHITE);
            g.setFont(UI.font(Math.max(10, s / 2)));
            String ini = name == null || name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
            int w = g.getFontMetrics().stringWidth(ini);
            g.drawString(ini, x + (s - w) / 2, y + s / 2 + s / 6);
        }
        g.setClip(old);
        g.setColor(new Color(143, 220, 221));
        g.setStroke(new BasicStroke(Math.max(1.5f, s / 40f)));
        g.draw(new Ellipse2D.Double(x, y, s, s));
        g.setStroke(new BasicStroke(1));
        if (oh != null) g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oh);
    }

    private void wrap(Graphics2D g, String t, int x, int y, int maxW, int lh, int maxLines) {
        String[] words = t.split(" ");
        StringBuilder line = new StringBuilder();
        int n = 0;
        for (String w : words) {
            String test = line.length() == 0 ? w : line + " " + w;
            if (g.getFontMetrics().stringWidth(test) > maxW && line.length() > 0) {
                g.drawString(line.toString(), x, y + n * lh);
                if (++n >= maxLines) return;
                line = new StringBuilder(w);
            } else {
                line = new StringBuilder(test);
            }
        }
        if (line.length() > 0 && n < maxLines) g.drawString(line.toString(), x, y + n * lh);
    }
}
