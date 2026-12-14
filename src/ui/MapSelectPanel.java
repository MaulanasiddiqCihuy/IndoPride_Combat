package ui;

import assets.Backdrop;
import controller.InputHandler;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;
import main.Main;
import model.CharacterData;

/** Pilih latar (map babak) setelah kedua pemain mengunci karakter. Kotak "?" = map acak. */
public class MapSelectPanel extends ScreenPanel {
    private static final int COLS = 10, CW = 88, CH = 50, GAP = 6, GY = 336;
    private final InputHandler in;
    private final List<Backdrop.Info> maps = Backdrop.maps();
    private final int total = maps.size() + 1;           // indeks 0 = "?" acak
    private int sel = 0;
    private CharacterData p1, p2;
    private boolean vsCpu;
    private Backdrop.Bg preview;
    private int previewFor = -2;
    private final Random rnd = new Random();

    public MapSelectPanel(InputHandler in) {
        this.in = in;
        backAction = Main::openSelectAgain;
        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int i = at(toLogical(e.getPoint()));
                if (i >= 0) sel = i;
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int i = at(toLogical(e.getPoint()));
                if (i >= 0) {
                    if (i == sel) confirm();
                    sel = i;
                }
            }
        });
    }

    public void setup(CharacterData a, CharacterData b, boolean cpu) {
        p1 = a;
        p2 = b;
        vsCpu = cpu;
    }

    @Override
    public void onShow() {
        super.onShow();
        sel = 0;
        previewFor = -2;
    }

    private int gx() {
        return (W - (COLS * CW + (COLS - 1) * GAP)) / 2;
    }

    private int at(java.awt.geom.Point2D.Double p) {
        for (int i = 0; i < total; i++) {
            int x = gx() + (i % COLS) * (CW + GAP), y = GY + (i / COLS) * (CH + GAP);
            if (p.x >= x && p.x <= x + CW && p.y >= y && p.y <= y + CH) return i;
        }
        return -1;
    }

    private void confirm() {
        String id = sel == 0 ? maps.get(rnd.nextInt(maps.size())).id : maps.get(sel - 1).id;
        Main.startBattle(p1, p2, vsCpu, id);
    }

    @Override
    protected void update() {
        if (in.wasPressed(KeyEvent.VK_ESCAPE, KeyEvent.VK_R, KeyEvent.VK_BACK_SPACE)) {
            Main.openSelectAgain();
            return;
        }
        int rows = (total + COLS - 1) / COLS;
        int col = sel % COLS, row = sel / COLS;
        if (in.wasPressed(KeyEvent.VK_A, KeyEvent.VK_LEFT)) col = (col + COLS - 1) % COLS;
        if (in.wasPressed(KeyEvent.VK_D, KeyEvent.VK_RIGHT)) col = (col + 1) % COLS;
        if (in.wasPressed(KeyEvent.VK_W, KeyEvent.VK_UP)) row = (row + rows - 1) % rows;
        if (in.wasPressed(KeyEvent.VK_S, KeyEvent.VK_DOWN)) row = (row + 1) % rows;
        int n = row * COLS + col;
        if (n < total) sel = n;
        if (in.wasPressed(KeyEvent.VK_ENTER, KeyEvent.VK_F, KeyEvent.VK_SPACE, KeyEvent.VK_COMMA, KeyEvent.VK_NUMPAD1)) confirm();
        if (sel != previewFor) {
            previewFor = sel;
            preview = sel == 0 ? null : Backdrop.load(maps.get(sel - 1).id);
        }
    }

    @Override
    protected void draw(Graphics2D g) {
        UI.arcadeBackground(g, tick);
        g.setFont(UI.font(30));
        UI.outlineCenter(g, "PILIH MAP", W / 2, 44, new Color(143, 220, 221), Color.BLACK, 3);
        // pratinjau besar (animasi)
        int pw = 400, ph = 225, px = (W - pw) / 2, py = 54;
        g.setColor(new Color(0, 0, 0, 200));
        g.fillRoundRect(px - 6, py - 6, pw + 12, ph + 12, 16, 16);
        if (sel == 0 || preview == null) {
            g.setColor(new Color(10, 47, 48));
            g.fillRect(px, py, pw, ph);
            g.setFont(UI.font(120));
            g.setColor(new Color(143, 220, 221));
            UI.centerText(g, "?", W / 2, py + 160);
        } else {
            BufferedImage f = preview.frame(tick);
            if (f != null) g.drawImage(f, px, py, pw, ph, null);
        }
        g.setColor(new Color(143, 220, 221));
        g.setStroke(new BasicStroke(3));
        g.drawRect(px, py, pw, ph);
        g.setFont(UI.font(22));
        String name = sel == 0 ? "MAP ACAK" : maps.get(sel - 1).name;
        UI.outlineCenter(g, name, W / 2, py + ph + 30, Color.WHITE, Color.BLACK, 2);
        g.setFont(UI.font(13));
        g.setColor(new Color(190, 200, 235));
        UI.centerText(g, sel == 0 ? "Pilih map secara acak" : maps.get(sel - 1).group, W / 2, py + ph + 46);
        // petarung
        g.setFont(UI.font(15));
        g.setColor(new Color(255, 140, 140));
        g.drawString(p1 == null ? "" : p1.name, 30, 120);
        g.setColor(new Color(140, 180, 255));
        String n2 = p2 == null ? "" : p2.name;
        g.drawString(n2, W - 30 - g.getFontMetrics().stringWidth(n2), 120);
        // grid
        for (int i = 0; i < total; i++) {
            int x = gx() + (i % COLS) * (CW + GAP), y = GY + (i / COLS) * (CH + GAP);
            g.setColor(new Color(7, 37, 37));
            g.fillRoundRect(x, y, CW, CH, 8, 8);
            if (i == 0) {
                g.setFont(UI.font(36));
                g.setColor(new Color(143, 220, 221));
                UI.centerText(g, "?", x + CW / 2, y + 38);
            } else {
                BufferedImage t = Backdrop.thumb(maps.get(i - 1).id, CW, CH);
                if (t != null) g.drawImage(t, x, y, null);
            }
            boolean on = i == sel;
            g.setColor(on ? new Color(143, 220, 221) : new Color(226, 246, 246, 60));
            g.setStroke(new BasicStroke(on ? 4 : 1.5f));
            g.drawRoundRect(x, y, CW, CH, 8, 8);
        }
        g.setFont(UI.font(12));
        g.setColor(new Color(226, 246, 246));
        UI.centerText(g, "W A S D / PANAH : PILIH     ENTER / F : MULAI     ESC : KEMBALI     ? = ACAK", W / 2, 528);
    }
}
