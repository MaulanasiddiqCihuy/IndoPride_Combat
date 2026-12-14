package ui;

import assets.FighterRenderer;
import controller.InputHandler;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.io.File;
import exception.SaveException;
import logic.SurvivalSave;
import model.Account;
import util.AppLog;
import main.Main;
import model.CharacterData;
import model.Progress;

/** Penjelasan mode Bertahan + pilih karakter, sebelum masuk arena. */
public class SurvivalIntroPanel extends ScreenPanel {
    private final InputHandler in;
    private final List<CharacterData> heroes = new ArrayList<>();
    private int sel = 0;
    // ATRIBUSI AI (Claude): tombol lanjutkan permainan dibuat dengan bantuan AI.
    private static final Rectangle RESUME = new Rectangle(752, 44, 178, 34);
    private SurvivalSave save;
    private String message = "";
    private static final Rectangle LEFT = new Rectangle(640, 270, 40, 60), RIGHT = new Rectangle(880, 270, 40, 60),
            START = new Rectangle(640, 440, 280, 46);

    private static final String[][] RULES = {
        {"CARA BERMAIN", "Lawan gelombang tikus yang datang terus-menerus.", "Kamu bertarung sampai darah habis (tidak ada akhir)."},
        {"SETIAP BABAK SELESAI", "Pilih 1 dari 3 peningkatan:"},
        {"DAMAGE", "Serangan karakter makin sakit (+25% tiap pilihan)."},
        {"DARAH", "Darah maks +50 (100 jadi 150). Pulih 2% per detik jika", "3 detik tidak terkena damage."},
        {"PERTAHANAN", "Perisai 50. Jika pecah: musuh sekitar terkena CC (stun),", "energi/mana 4x lebih cepat selama 5 detik. Perisai muncul", "lagi di awal babak berikutnya."},
        {"MUSUH", "Makin lama makin sakit, tebal, agresif (spam serangan),", "dan jumlahnya makin banyak."},
        {"SKOR", "Skor = kill + bonus babak + waktu bertahan.", "Tersimpan di papan skor."},
    };

    public SurvivalIntroPanel(InputHandler in) {
        this.in = in;
        backAction = Main::showScoreboard;
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                Point2D.Double p = toLogical(e.getPoint());
                if (LEFT.contains(p)) move(-1);
                else if (RIGHT.contains(p)) move(1);
                else if (START.contains(p)) go();
                else if (RESUME.contains(p)) resume();
            }
        };
        addMouseListener(ma);
    }

    @Override
    public void onShow() {
        super.onShow();
        heroes.clear();
        for (CharacterData d : CharacterData.roster()) if (!d.isRat()) heroes.add(d);
        sel = 0;
        save = null;
        message = "";
        File f = SurvivalSave.fileFor(Account.currentName());
        if (Account.isLoggedIn() && f.isFile()) {
            try {
                save = SurvivalSave.read(f);
            } catch (SaveException e) {
                AppLog.warn("Simpanan tidak bisa dibaca", e);
                message = e.getMessage();
            }
        }
    }

    /** Simpanan hanya bisa dipakai sekali: berkasnya dihapus saat permainan dilanjutkan. */
    private void resume() {
        if (save == null) return;
        for (CharacterData d : heroes) {
            if (!d.id().equals(save.hero)) continue;
            if (!SurvivalSave.fileFor(Account.currentName()).delete()) {
                message = "BERKAS SIMPANAN TIDAK BISA DIHAPUS";
                return;
            }
            Main.resumeSurvival(d, save);
            return;
        }
        message = "KARAKTER SIMPANAN TIDAK DITEMUKAN";
    }

    private void move(int d) {
        if (heroes.isEmpty()) return;
        sel = (sel + d + heroes.size()) % heroes.size();
    }

    private boolean unlocked(CharacterData d) {
        return Progress.isUnlocked(d);
    }

    private void go() {
        if (heroes.isEmpty()) return;
        CharacterData d = heroes.get(sel);
        if (!unlocked(d)) return;
        Main.startSurvival(d);
    }

    @Override
    protected void update() {
        if (in.wasPressed(KeyEvent.VK_ESCAPE)) Main.showScoreboard();
        else if (in.wasPressed(KeyEvent.VK_L)) resume();
        else if (in.wasPressed(KeyEvent.VK_A, KeyEvent.VK_LEFT)) move(-1);
        else if (in.wasPressed(KeyEvent.VK_D, KeyEvent.VK_RIGHT)) move(1);
        else if (in.wasPressed(KeyEvent.VK_ENTER, KeyEvent.VK_F, KeyEvent.VK_SPACE)) go();
    }

    @Override
    protected void draw(Graphics2D g) {
        UI.arcadeBackground(g, tick);
        g.setFont(UI.font(36));
        UI.fitOutlineCenter(g, "PERTARUNGAN BERTAHAN", W / 2, 66, 700, 36, new Color(143, 220, 221), new Color(30, 8, 20), 3);

        if (save != null) {
            g.setColor(new Color(143, 220, 221));
            g.fillRoundRect(RESUME.x, RESUME.y, RESUME.width, RESUME.height, 14, 14);
            g.setColor(new Color(5, 27, 28));
            g.setFont(UI.font(12));
            UI.centerText(g, "L : LANJUTKAN BABAK " + save.round, RESUME.x + RESUME.width / 2, RESUME.y + 22);
        }
        if (!message.isEmpty()) {
            g.setColor(new Color(255, 120, 110));
            g.setFont(UI.font(12));
            UI.centerText(g, message, W / 2, 84);
        }

        // panel penjelasan
        g.setColor(new Color(5, 27, 28, 215));
        g.fillRoundRect(30, 90, 580, 400, 18, 18);
        g.setColor(new Color(226, 246, 246, 150));
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(30, 90, 580, 400, 18, 18);
        g.setStroke(new BasicStroke(1));
        int y = 118;
        Color[] tc = {new Color(143, 220, 221), new Color(143, 220, 221), new Color(255, 120, 80), new Color(100, 225, 120),
            new Color(110, 205, 255), new Color(143, 220, 221), new Color(143, 220, 221)};
        for (int i = 0; i < RULES.length; i++) {
            g.setFont(UI.font(13));
            g.setColor(tc[i]);
            g.drawString(RULES[i][0], 48, y);
            g.setColor(Color.WHITE);
            g.setFont(UI.font(12));
            for (int k = 1; k < RULES[i].length; k++) {
                g.drawString(RULES[i][k], i >= 2 && i <= 4 ? 170 : 48, y + (i >= 2 && i <= 4 ? (k - 1) * 17 : k * 17));
            }
            int lines = RULES[i].length - 1;
            y += (i >= 2 && i <= 4 ? Math.max(1, lines) * 17 : (lines + 1) * 17) + 12;
        }
        g.setFont(UI.font(11));
        g.setColor(new Color(226, 246, 246));
        g.drawString("Kontrol sesuai Pengaturan (bawaan: A/D jalan, W lompat, F pukul, X tendang, R blok, G/H/T skill).", 48, 478);

        // pilih karakter
        g.setColor(new Color(5, 27, 28, 215));
        g.fillRoundRect(630, 90, 300, 400, 18, 18);
        g.setColor(new Color(226, 246, 246, 150));
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(630, 90, 300, 400, 18, 18);
        g.setStroke(new BasicStroke(1));
        g.setFont(UI.font(14));
        g.setColor(new Color(143, 220, 221));
        UI.centerText(g, "PILIH KARAKTER", 780, 118);
        if (!heroes.isEmpty()) {
            CharacterData d = heroes.get(sel);
            boolean ok = unlocked(d);
            g.setColor(Color.BLACK);
            g.fillRoundRect(700, 134, 160, 160, 14, 14);
            FighterRenderer.drawPortrait(g, d, 704, 138, 152, 152);
            if (!ok) {
                g.setColor(new Color(0, 0, 0, 170));
                g.fillRect(704, 138, 152, 152);
                g.setFont(UI.font(20));
                UI.outlineCenter(g, "TERKUNCI", 780, 224, new Color(255, 120, 110), Color.BLACK, 2);
            }
            g.setFont(UI.font(22));
            UI.fitOutlineCenter(g, d.name, 780, 330, 260, 22, Color.WHITE, d.color.darker(), 2);
            g.setFont(UI.font(11));
            g.setColor(new Color(226, 246, 246));
            UI.fitCenter(g, d.noSkills ? "Tanpa skill" : d.skill1Name + " / " + d.skill2Name
                    + (d.skill3Name.isEmpty() ? "" : " / " + d.skill3Name), 780, 352, 270, 11);
            g.setFont(UI.font(11));
            g.setColor(new Color(150, 160, 200));
            UI.centerText(g, (sel + 1) + " / " + heroes.size(), 780, 372);
            if (!ok) {
                UI.centerText(g, "Tamatkan babak Petualangan untuk membukanya", 780, 392);
            }
            arrow(g, LEFT, true);
            arrow(g, RIGHT, false);
            // tombol mulai
            boolean pulse = (tick / 20) % 2 == 0;
            g.setColor(ok ? (pulse ? new Color(143, 220, 221) : new Color(143, 220, 221)) : new Color(27, 115, 118));
            g.fillRoundRect(START.x, START.y, START.width, START.height, 16, 16);
            g.setFont(UI.font(20));
            UI.fitOutlineCenter(g, "MULAI", START.x + START.width / 2, START.y + 31, 200, 20,
                    ok ? new Color(60, 24, 10) : new Color(200, 200, 210), ok ? new Color(255, 240, 180) : Color.BLACK, 1);
        }
        g.setFont(UI.font(11));
        g.setColor(new Color(226, 246, 246, 210));
        UI.centerText(g, "A / D : GANTI KARAKTER        ENTER : MULAI        ESC : KEMBALI", W / 2, 520);
    }

    private void arrow(Graphics2D g, Rectangle r, boolean left) {
        g.setColor(new Color(143, 220, 221));
        int cx = r.x + r.width / 2, cy = r.y + r.height / 2;
        int[] xs = left ? new int[]{cx + 10, cx + 10, cx - 12} : new int[]{cx - 10, cx - 10, cx + 12};
        g.fillPolygon(xs, new int[]{cy - 16, cy + 16, cy}, 3);
    }
}
