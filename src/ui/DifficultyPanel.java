package ui;

import controller.InputHandler;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import main.Main;
import model.GameMode;
import model.Settings;

/** Pilih tingkat kesulitan komputer sebelum memilih karakter (mode Play vs Computer). */
public class DifficultyPanel extends ScreenPanel {
    private static final String[] NAMES = {"MUDAH", "SEDANG", "SULIT", "AHLI"};
    private static final String[] DESC = {
        "Lawan jarang menghindar dan menyerang pelan.",
        "Seimbang: kadang menangkis, kadang menyerang.",
        "Sering menghindar, menangkis, dan membalas cepat.",
        "Refleks tercepat. Hampir tidak memberi celah."};
    private static final Color[] COL = {new Color(110, 220, 120), new Color(143, 220, 221), new Color(255, 140, 50), new Color(240, 60, 60)};
    private static final int RX = 250, RW = 460, RY0 = 150, RGAP = 78, RH = 64;
    private final InputHandler in;
    private int sel;

    public DifficultyPanel(InputHandler in) {
        this.in = in;
        backAction = Main::showMenu;
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int i = rowAt(e);
                if (i >= 0) sel = i;
            }

            @Override
            public void mousePressed(MouseEvent e) {
                int i = rowAt(e);
                if (i >= 0) {
                    sel = i;
                    choose();
                }
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    private int rowAt(MouseEvent e) {
        var p = toLogical(e.getPoint());
        for (int i = 0; i < NAMES.length; i++) {
            int y = RY0 + i * RGAP;
            if (p.x >= RX && p.x <= RX + RW && p.y >= y && p.y <= y + RH) return i;
        }
        return -1;
    }

    @Override
    public void onShow() {
        super.onShow();
        sel = Math.max(0, Math.min(NAMES.length - 1, Settings.aiLevel));
    }

    private void choose() {
        Settings.aiLevel = sel;
        Settings.save();
        Main.openSelect(GameMode.VS_CPU);
    }

    @Override
    protected void update() {
        if (in.wasPressed(KeyEvent.VK_ESCAPE)) {
            Main.showMenu();
            return;
        }
        if (in.wasPressed(KeyEvent.VK_W, KeyEvent.VK_UP)) sel = (sel + NAMES.length - 1) % NAMES.length;
        if (in.wasPressed(KeyEvent.VK_S, KeyEvent.VK_DOWN)) sel = (sel + 1) % NAMES.length;
        if (in.wasPressed(KeyEvent.VK_ENTER, KeyEvent.VK_F, KeyEvent.VK_SPACE)) choose();
    }

    @Override
    protected void draw(Graphics2D g) {
        UI.arcadeBackground(g, tick);
        g.setFont(UI.font(34));
        UI.outlineCenter(g, "KESULITAN KOMPUTER", W / 2, 70, new Color(143, 220, 221), Color.BLACK, 3);
        for (int i = 0; i < NAMES.length; i++) {
            int y = RY0 + i * RGAP;
            boolean on = i == sel;
            g.setColor(on ? new Color(14, 63, 65, 240) : new Color(6, 33, 33, 215));
            g.fillRoundRect(RX, y, RW, RH, 14, 14);
            g.setColor(on ? COL[i] : new Color(226, 246, 246, 60));
            g.setStroke(new BasicStroke(on ? 3 : 1.5f));
            g.drawRoundRect(RX, y, RW, RH, 14, 14);
            g.setFont(UI.font(22));
            g.setColor(COL[i]);
            g.drawString(model.I18n.t(NAMES[i]), RX + 24, y + 28);
            g.setFont(UI.font(11));
            g.setColor(new Color(226, 246, 246));
            UI.fitLeft(g, DESC[i], RX + 24, y + 50, RW - 48, 11);
        }
        g.setFont(UI.font(12));
        g.setColor(new Color(205, 210, 232));
        UI.centerText(g, "W/S : PILIH    ENTER : LANJUT    ESC : KEMBALI", W / 2, 520);
    }
}
