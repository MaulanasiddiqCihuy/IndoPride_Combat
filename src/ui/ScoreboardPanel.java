package ui;

import controller.InputHandler;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.io.File;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import controller.ScoreController;
import exception.DatabaseException;
import exception.GameException;
import util.AppLog;
import javax.swing.SwingWorker;
import java.util.concurrent.ExecutionException;
import logic.ScoreCalculator;
import main.Main;
import model.Account;
import model.Score;

/** Papan skor mode Bertahan + tombol Ikut Pertarungan, Cetak TXT, Cetak CSV. */
// ATRIBUSI AI (Claude): pemanggilan database diganti lewat controller + penanganan GameException dibuat dengan bantuan AI
//   (syarat 4 dan 7); tampilan/logika lain tidak diubah.
public class ScoreboardPanel extends ScreenPanel {
    private final ScoreController ctrl = new ScoreController();
    private final InputHandler in;
    private List<Score> rows;
    private String error = "";
    private String toast = "";
    private int toastTimer = 0;
    private int sel = 0;
    private static final String[] BTN = {"IKUT PERTARUNGAN", "CETAK TXT", "CETAK CSV", "KEMBALI"};
    private static final Rectangle[] R = {new Rectangle(40, 478, 290, 40), new Rectangle(344, 478, 170, 40),
        new Rectangle(528, 478, 170, 40), new Rectangle(712, 478, 170, 40)};

    public ScoreboardPanel(InputHandler in) {
        this.in = in;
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
        reload();
        sel = 0;
    }

    // ATRIBUSI AI (Claude): papan skor: satu nama pemain hanya tampil sekali (logic.ScoreBoard.bestPerPlayer) dengan bantuan AI.
    private void reload() {
        try {
            rows = ctrl.ranking(10);
            error = "";
        } catch (DatabaseException e) {
            rows = null;
            error = e.getMessage();
        }
    }

    private void act() {
        switch (sel) {
            case 0:
                Main.openSurvivalIntro();
                break;
            case 1:
                export(false);
                break;
            case 2:
                export(true);
                break;
            default:
                Main.showMenu();
        }
    }

    private void say(String t) {
        toast = t;
        toastTimer = 240;
    }

    /** Cetak seluruh papan skor (maks 1000 baris) ke file TXT / CSV pilihan pemain. */
    private void export(boolean asCsv) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle(asCsv ? "Simpan papan skor (CSV)" : "Simpan papan skor (TXT)");
        fc.setSelectedFile(new File(asCsv ? "papan_skor.csv" : "papan_skor.txt"));
        int r = fc.showSaveDialog(this);
        in.clearAll();
        if (r != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        String name = f.getName().toLowerCase();
        if (!name.endsWith(asCsv ? ".csv" : ".txt")) f = new File(f.getPath() + (asCsv ? ".csv" : ".txt"));
        if (f.exists() && JOptionPane.showConfirmDialog(this, "File sudah ada. Timpa?", "Konfirmasi", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            in.clearAll();
            return;
        }
        in.clearAll();
        exportInBackground(f, asCsv);
    }

    // ATRIBUSI AI (Claude): ekspor dengan SwingWorker dibuat dengan bantuan AI (syarat 6).
    /** Membaca database dan menulis berkas di thread latar supaya layar tidak membeku. */
    private void exportInBackground(File f, boolean asCsv) {
        say("MENYIMPAN...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws GameException {
                ctrl.export(f, asCsv);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    say("TERSIMPAN: " + f.getName());
                } catch (ExecutionException e) {          // database mati / berkas tidak bisa ditulis
                    AppLog.warn("Ekspor papan skor gagal", e);
                    say(e.getCause() instanceof GameException ? e.getCause().getMessage() : "GAGAL MENYIMPAN BERKAS");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private static String cut(String s, int n) {
        return s == null ? "" : (s.length() > n ? s.substring(0, n) : s);
    }

    @Override
    protected void update() {
        if (toastTimer > 0) toastTimer--;
        if (in.wasPressed(KeyEvent.VK_ESCAPE)) Main.showMenu();
        else if (in.wasPressed(KeyEvent.VK_A, KeyEvent.VK_LEFT)) sel = (sel + BTN.length - 1) % BTN.length;
        else if (in.wasPressed(KeyEvent.VK_D, KeyEvent.VK_RIGHT)) sel = (sel + 1) % BTN.length;
        else if (in.wasPressed(KeyEvent.VK_ENTER, KeyEvent.VK_F, KeyEvent.VK_SPACE)) act();
        else if (in.wasPressed(KeyEvent.VK_F5)) reload();
    }

    @Override
    protected void draw(Graphics2D g) {
        UI.arcadeBackground(g, tick);
        g.setFont(UI.font(40));
        UI.fitOutlineCenter(g, "PAPAN SKOR", W / 2, 62, 600, 40, new Color(143, 220, 221), new Color(30, 8, 20), 3);
        g.setFont(UI.font(12));
        g.setColor(new Color(226, 246, 246, 220));
        UI.centerText(g, "Skor terbaik tiap pemain  ·  10 teratas", W / 2, 86);

        g.setColor(new Color(5, 27, 28, 220));
        g.fillRoundRect(40, 98, 880, 366, 18, 18);
        g.setColor(new Color(226, 246, 246, 150));
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(40, 98, 880, 366, 18, 18);
        g.setStroke(new BasicStroke(1));

        int[] cx = {60, 110, 330, 520, 610, 700, 770};
        String[] head = {"#", "PEMAIN", "KARAKTER", "BABAK", "WAKTU", "KILL", "SKOR"};
        g.setFont(UI.font(13));
        g.setColor(new Color(143, 220, 221));
        for (int i = 0; i < head.length; i++) g.drawString(head[i], cx[i], 124);
        g.setColor(new Color(226, 246, 246, 60));
        g.drawLine(54, 132, 906, 132);

        if (rows == null) {
            g.setFont(UI.font(15));
            g.setColor(new Color(255, 130, 110));
            UI.fitCenter(g, error.isEmpty() ? "Database tidak terhubung" : error, W / 2, 270, 800, 15);
        } else if (rows.isEmpty()) {
            g.setFont(UI.font(16));
            g.setColor(new Color(226, 246, 246));
            UI.centerText(g, "Belum ada skor. Jadilah yang pertama - klik IKUT PERTARUNGAN!", W / 2, 270);
        } else {
            String me = Account.shownName();
            for (int i = 0; i < rows.size(); i++) {
                Score s = rows.get(i);
                int y = 160 + i * 31;
                boolean mine = s.player.equalsIgnoreCase(me);
                if (mine) {
                    g.setColor(new Color(143, 220, 221, 40));
                    g.fillRoundRect(50, y - 20, 860, 27, 10, 10);
                }
                Color c = i == 0 ? new Color(143, 220, 221) : i == 1 ? new Color(226, 246, 246) : i == 2 ? new Color(143, 220, 221) : Color.WHITE;
                g.setFont(UI.font(15));
                g.setColor(c);
                g.drawString(String.valueOf(i + 1), cx[0], y);
                g.setFont(UI.font(14));
                UI.fitLeft(g, s.player, cx[1], y, 205, 14);
                UI.fitLeft(g, s.hero, cx[2], y, 175, 14);
                g.setFont(UI.font(14));
                g.drawString(String.valueOf(s.rounds), cx[3], y);
                g.drawString(ScoreCalculator.formatTime(s.seconds), cx[4], y);
                g.drawString(String.valueOf(s.kills), cx[5], y);
                g.setFont(UI.font(15));
                g.drawString(String.valueOf(s.score), cx[6], y);
            }
        }

        for (int i = 0; i < R.length; i++) {
            Rectangle r = R[i];
            UI.imageButton(g, UI.RECT, r.x, r.y - 4, r.width, r.height + 8, BTN[i], i == 0 ? 22 : 18, sel == i, true);
        }
        if (toastTimer > 0) {
            g.setFont(UI.font(13));
            g.setColor(new Color(140, 255, 170, Math.min(255, toastTimer * 6)));
            UI.fitCenter(g, toast, W / 2, 470, 800, 13);
        }
        g.setFont(UI.font(11));
        g.setColor(new Color(226, 246, 246, 200));
        UI.centerText(g, "A / D : PILIH TOMBOL        ENTER : OK        F5 : MUAT ULANG        ESC : MENU", W / 2, 534);
    }
}
