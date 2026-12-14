package ui;

import assets.AssetManager;
import controller.InputHandler;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.List;
import main.Main;
import model.CharacterData;
import model.I18n;
import model.Progress;
import model.Settings;

/** Galeri karakter: potret, statistik, dan penjelasan 3 skill (dari CharacterInfo). */
public class CharacterGalleryPanel extends ScreenPanel {
    private final InputHandler in;
    private final List<CharacterData> roster = CharacterData.roster();
    private int sel;
    private int mouseX = -1, mouseY = -1;
    private static final java.awt.Rectangle USE_BTN = new java.awt.Rectangle(60, 448, 280, 40);
    private String toast = "";
    private int toastTimer;

    public CharacterGalleryPanel(InputHandler in) {
        this.in = in;
        backAction = Main::showMenu;
        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                var p = toLogical(e.getPoint());
                mouseX = (int) p.x;
                mouseY = (int) p.y;
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                var p = toLogical(e.getPoint());
                if (USE_BTN.contains(p.x, p.y)) equipSel();
                else if (p.x < 60) move(-1);
                else if (p.x > W - 60) move(1);
            }
        });
    }

    private void move(int d) {
        sel = (sel + d + roster.size()) % roster.size();
    }

    @Override
    public void onShow() {
        super.onShow();
        sel = 0;
        CharacterData eq = Progress.equippedHero();       // mulai dari karakter yang sedang digunakan
        if (eq != null) for (int i = 0; i < roster.size(); i++) if (roster.get(i).id().equals(eq.id())) sel = i;
        toastTimer = 0;
    }

    // ATRIBUSI AI (Claude): tombol GUNAKAN / DIGUNAKAN / terkunci (equipSel, drawUseButton) dibuat dengan bantuan AI.
    /** Menggunakan karakter yang sedang dilihat (hanya jika sudah dimiliki). */
    private void equipSel() {
        CharacterData d = roster.get(sel);
        if (!Progress.isUnlocked(d)) {
            toast = "TERKUNCI  -  MENANGKAN BABAK PETUALANGAN UNTUK MEMBUKA";
            toastTimer = 150;
        } else if (Progress.isEquipped(d)) {
            toast = "";
            toastTimer = 0;
        } else {
            Progress.equip(d);
            toast = d.name.toUpperCase() + "  DIGUNAKAN";
            toastTimer = 110;
        }
    }

    @Override
    protected void update() {
        if (in.wasPressed(KeyEvent.VK_ESCAPE)) {
            Main.showMenu();
            return;
        }
        if (toastTimer > 0) toastTimer--;
        if (in.wasPressed(KeyEvent.VK_ENTER, KeyEvent.VK_F, KeyEvent.VK_SPACE)) equipSel();
        if (in.wasPressed(KeyEvent.VK_A, KeyEvent.VK_LEFT, KeyEvent.VK_W, KeyEvent.VK_UP)) move(-1);
        if (in.wasPressed(KeyEvent.VK_D, KeyEvent.VK_RIGHT, KeyEvent.VK_S, KeyEvent.VK_DOWN)) move(1);
    }

    @Override
    protected void draw(Graphics2D g) {
        UI.arcadeBackground(g, tick);
        CharacterData d = roster.get(sel);
        g.setFont(UI.font(34));
        UI.fitOutlineCenter(g, d.name.toUpperCase(), W / 2, 62, 600, 34, new Color(143, 220, 221), Color.BLACK, 3);

        // potret + statistik
        BufferedImage pic = AssetManager.image("/assets/portraits/" + d.id() + ".png");
        g.setColor(new Color(6, 33, 33, 215));
        g.fillRoundRect(60, 100, 280, 340, 16, 16);
        g.setColor(new Color(226, 246, 246, 80));
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(60, 100, 280, 340, 16, 16);
        if (pic != null) {
            double k = Math.min(256.0 / pic.getWidth(), 250.0 / pic.getHeight());
            int pw = (int) (pic.getWidth() * k), ph = (int) (pic.getHeight() * k);
            g.drawImage(pic, 60 + (280 - pw) / 2, 108, pw, ph, null);
        }
        String[] st = {"POWER", "SPEED", "TECHNIQUE", "DEFENSE"};
        int[] val = {d.power, d.speed, d.technique, d.defense};
        for (int i = 0; i < 4; i++) {
            int y = 372 + i * 17;
            g.setFont(UI.font(11));
            g.setColor(Color.WHITE);
            g.drawString(I18n.t(st[i]), 76, y + 9);
            for (int k = 0; k < 10; k++) {
                g.setColor(k < val[i] ? new Color(143, 220, 221) : new Color(19, 83, 85));
                g.fillRect(170 + k * 15, y, 12, 11);
            }
        }

        // tombol GUNAKAN / DIGUNAKAN / terkunci
        drawUseButton(g, d);

        // skill
        String[][] sk = CharacterInfo.of(d.id());
        // ATRIBUSI AI (Claude): kartu skill disejajarkan dengan kolom karakter (potret + tombol GUNAKAN): atas y=100,
        //   bawah y=488, tiga kartu setinggi 120 px dengan jarak 14 px.
        int y = 100;
        for (int i = 0; i < 3; i++) {
            g.setColor(new Color(6, 33, 33, 215));
            g.fillRoundRect(370, y, 530, 120, 14, 14);
            g.setColor(new Color(226, 246, 246, 60));
            g.drawRoundRect(370, y, 530, 120, 14, 14);
            String nm = sk != null && i < sk.length ? sk[i][0] : (i == 0 ? d.skill1Name : i == 1 ? d.skill2Name : d.skill3Name);
            String ds = sk != null && i < sk.length ? sk[i][1] : "-";
            g.setFont(UI.font(16));
            g.setColor(new Color(143, 220, 221));
            g.drawString("SKILL " + (i + 1) + "  -  " + nm.toUpperCase(), 388, y + 36);
            wrap(g, ds, 388, y + 64, 494, 13, 19);
            y += 134;
        }
        g.setFont(UI.font(12));
        g.setColor(new Color(205, 210, 232));
        UI.centerText(g, (Settings.lang == 0 ? "A/D : GANTI KARAKTER    ENTER : GUNAKAN    ESC : KEMBALI    " : "A/D : CHANGE    ENTER : USE    ESC : BACK    ")
                + (sel + 1) + " / " + roster.size(), W / 2, 524);
    }

    private void drawUseButton(Graphics2D g, CharacterData d) {
        boolean owned = Progress.isUnlocked(d), cur = Progress.isEquipped(d);
        boolean hot = USE_BTN.contains(mouseX, mouseY) && owned && !cur;
        java.awt.Rectangle r = USE_BTN;
        UI.imageButton(g, UI.RECT, r.x, r.y - 6, r.width, r.height + 12, owned ? (cur ? "DIGUNAKAN" : "GUNAKAN") : "",
                20, hot || cur, owned);
        if (!owned) {                                   // belum dimiliki: ikon gembok + TERKUNCI
            MainMenuPanel.lockIcon(g, r.x + 96, r.y + 21, 26, Color.WHITE, new Color(20, 100, 102));
            g.setFont(UI.kenia(22));
            UI.outlineCenter(g, "TERKUNCI", r.x + 170, r.y + 29, Color.WHITE, new Color(4, 50, 52), 1);
        }
        if (toastTimer > 0 && !toast.isEmpty()) {
            g.setFont(UI.font(11));
            g.setColor(new Color(255, 226, 150, Math.min(255, toastTimer * 8)));
            UI.fitCenter(g, toast, r.x + r.width / 2, r.y - 8, 330, 11);
        }
    }

    /** Teks panjang dibungkus ke beberapa baris. */
    private static void wrap(Graphics2D g, String text, int x, int y, int maxW, int size, int lineH) {
        g.setFont(UI.font(size));
        g.setColor(new Color(226, 246, 246));
        FontMetrics fm = g.getFontMetrics();
        StringBuilder line = new StringBuilder();
        int yy = y;
        for (String w : text.split(" ")) {
            String t = line.length() == 0 ? w : line + " " + w;
            if (fm.stringWidth(t) > maxW && line.length() > 0) {
                g.drawString(line.toString(), x, yy);
                yy += lineH;
                line = new StringBuilder(w);
            } else {
                line = new StringBuilder(t);
            }
        }
        if (line.length() > 0) g.drawString(line.toString(), x, yy);
    }
}
