package ui;

import assets.FighterRenderer;
import controller.InputHandler;
import entity.Fighter;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Random;
import main.Main;
import model.CharacterData;
import model.GameMode;
import model.Progress;

/**
 * Halaman pilih karakter: Player 1 (merah) di kiri, Player 2 / komputer (biru) di kanan,
 * semua karakter di tengah. Pilihan ditandai bingkai merah / biru yang tampil bersamaan.
 */
public class CharacterSelectPanel extends ScreenPanel {
    private static final int GAP = 6, GY = 150;
    private int COLS = 3, CELL = 72, GX = 366;     // dihitung otomatis dari jumlah karakter (responsif)

    private final InputHandler in;
    private final List<CharacterData> roster = CharacterData.roster();
    private final int total = roster.size() + 1;       // + 1 sel RANDOM
    {
        COLS = total > 12 ? 4 : 3;
        int rows = (total + COLS - 1) / COLS;
        CELL = Math.min(72, Math.min((300 - (COLS - 1) * GAP) / COLS, (316 - (rows - 1) * GAP) / rows));
        GX = (ScreenPanel.W - (COLS * CELL + (COLS - 1) * GAP)) / 2;
    }
    private final int randomIdx = roster.size();
    private final Fighter[] pv1 = new Fighter[roster.size()];
    private final Fighter[] pv2 = new Fighter[roster.size()];
    private final Random rnd = new Random();

    private GameMode mode = GameMode.VS_CPU;
    private int i1, i2, cpuRoll;
    private boolean ok1, ok2;
    private boolean keepOnShow;                          // true = jangan reset pilihan saat layar tampil lagi
    private int lockedMsg;                              // pesan "terkunci" sesaat
    private int firstOpen() {
        for (int i = 0; i < roster.size(); i++) if (Progress.isUnlocked(roster.get(i))) return i;
        return 0;
    }

    private boolean locked(int idx) {
        return idx < roster.size() && !Progress.isUnlocked(roster.get(idx));
    }

    private int randomUnlocked() {
        java.util.List<Integer> open = new java.util.ArrayList<>();
        for (int i = 0; i < roster.size(); i++) if (Progress.isUnlocked(roster.get(i))) open.add(i);
        return open.get(rnd.nextInt(open.size()));
    }

    public CharacterSelectPanel(InputHandler in) {
        this.in = in;
        for (int i = 0; i < roster.size(); i++) {
            pv1[i] = new Fighter(roster.get(i), 0, true);
            pv2[i] = new Fighter(roster.get(i), 0, false);
        }
    }

    public void setMode(GameMode m) {
        mode = m;
    }

    /** Layar tampil lagi tanpa mereset pilihan karakter (dipanggil saat kembali dari pilih peta). */
    public void keepNext() {
        keepOnShow = true;
    }

    @Override
    public void onShow() {
        super.onShow();
        if (keepOnShow) {                       // kembali dari pilih peta: pilihan tetap, tinggal mengunci ulang
            keepOnShow = false;
            ok1 = ok2 = false;
            lockedMsg = 0;
            cpuRoll = 0;
            return;
        }
        i1 = firstOpen();
        // ATRIBUSI AI (Claude): karakter yang digunakan jadi pilihan awal P1 (dibuat dengan bantuan AI).
        CharacterData eq = Progress.equippedHero();          // karakter yang digunakan di menu utama jadi pilihan awal P1
        if (eq != null) for (int i = 0; i < roster.size(); i++) if (roster.get(i).id().equals(eq.id())) i1 = i;
        i2 = mode == GameMode.LOCAL ? firstOpen() : 1;
        ok1 = ok2 = false;
        lockedMsg = 0;
        cpuRoll = 0;
    }

    private int move(int idx, boolean l, boolean r, boolean u, boolean d) {
        int col = idx % COLS, row = idx / COLS;
        int rows = (total + COLS - 1) / COLS;
        if (l) col = (col + COLS - 1) % COLS;
        if (r) col = (col + 1) % COLS;
        if (u) row = (row + rows - 1) % rows;
        if (d) row = (row + 1) % rows;
        int n = row * COLS + col;
        return n < total ? n : idx;
    }

    @Override
    protected void update() {
        if (lockedMsg > 0) lockedMsg--;
        if (in.wasPressed(KeyEvent.VK_ESCAPE)) {
            Main.showMenu();
            return;
        }
        // ---- Player 1 ----
        boolean l1 = in.wasPressed(KeyEvent.VK_A), r1 = in.wasPressed(KeyEvent.VK_D);
        boolean u1 = in.wasPressed(KeyEvent.VK_W), d1 = in.wasPressed(KeyEvent.VK_S);
        boolean c1 = in.wasPressed(KeyEvent.VK_F), b1 = in.wasPressed(KeyEvent.VK_R);
        // ---- Player 2 ----
        boolean l2 = in.wasPressed(KeyEvent.VK_LEFT), r2 = in.wasPressed(KeyEvent.VK_RIGHT);
        boolean u2 = in.wasPressed(KeyEvent.VK_UP), d2 = in.wasPressed(KeyEvent.VK_DOWN);
        boolean c2 = in.wasPressed(KeyEvent.VK_NUMPAD1, KeyEvent.VK_COMMA, KeyEvent.VK_ENTER, KeyEvent.VK_PERIOD, KeyEvent.VK_SLASH)
                | in.wasPressed(model.Keymap.codes(1, model.Keymap.ATTACK));
        boolean b2 = in.wasPressed(KeyEvent.VK_NUMPAD4, KeyEvent.VK_M, KeyEvent.VK_BACK_SPACE);
        boolean enter = in.wasPressed(KeyEvent.VK_ENTER, KeyEvent.VK_SPACE);

        if (mode == GameMode.VIEW) {          // hanya melihat-lihat
            i1 = move(i1, l1, r1, u1, d1);
            i2 = move(i2, l2, r2, u2, d2);
            return;
        }

        if (!ok1) i1 = move(i1, l1, r1, u1, d1);
        if (mode == GameMode.LOCAL && !ok2) i2 = move(i2, l2, r2, u2, d2);

        if (c1) {
            if (!ok1) {
                if (locked(i1)) {
                    lockedMsg = 120;
                    return;
                }
                if (i1 == randomIdx) i1 = randomUnlocked();
                ok1 = true;
                if (mode == GameMode.TRAIN) ok2 = true;      // latihan: lawan = dummy, tidak perlu memilih
                if (mode == GameMode.VS_CPU) cpuRoll = 75;
            } else if (ready()) {
                start();
                return;
            }
        }
        if (b1 && ok1) {
            ok1 = false;
            if (mode == GameMode.TRAIN) ok2 = false;
            if (mode == GameMode.VS_CPU) {
                ok2 = false;
                cpuRoll = 0;
            }
        }
        if (mode == GameMode.LOCAL) {
            if (c2) {
                if (!ok2) {                                  // Player 2 bebas memilih semua hero (tidak ada kunci)
                    if (i2 == randomIdx) i2 = rnd.nextInt(roster.size());
                    ok2 = true;
                } else if (ready()) {
                    start();
                    return;
                }
            }
            if (b2 && ok2) ok2 = false;
        }
        if (enter && ready() && mode != GameMode.LOCAL) {      // LOCAL: ENTER dipakai Player 2 untuk mengunci
            start();
            return;
        }
        if (enter && !ok1 && mode != GameMode.VIEW && locked(i1)) lockedMsg = 120;

        // Komputer "mengacak" pilihannya setelah Player 1 memilih
        if (mode == GameMode.VS_CPU && ok1 && !ok2 && cpuRoll > 0) {
            cpuRoll--;
            if (tick % 5 == 0) i2 = rnd.nextInt(roster.size());
            if (cpuRoll == 0) {
                i2 = rnd.nextInt(roster.size());
                ok2 = true;
            }
        }
    }

    private boolean ready() {
        return ok1 && ok2;
    }

    private void start() {
        if (mode == GameMode.TRAIN) Main.startTraining(roster.get(i1));
        else Main.openMapSelect(roster.get(i1), roster.get(i2), mode == GameMode.VS_CPU);
    }

    // ------------------------------------------------------------------ gambar
    @Override
    protected void draw(Graphics2D g) {
        UI.arcadeBackground(g, tick);

        g.setFont(UI.font(34));
        UI.outlineCenter(g, mode == GameMode.VIEW ? "CHARACTER LIST" : "CHOOSE YOUR FIGHTER", W / 2, 52,
                new Color(143, 220, 221), Color.BLACK, 3);
        g.setFont(UI.font(15));
        g.setColor(Color.WHITE);
        String sub = mode == GameMode.TRAIN ? "TRAINING MODE"
                : mode == GameMode.VS_CPU ? "1 ON 1  -  VS COMPUTER"
                : mode == GameMode.LOCAL ? "1 ON 1  -  LOCAL BATTLE" : "ESC : BACK";
        UI.centerText(g, sub, W / 2, 78);

        drawSide(g, true, i1, ok1, "PLAYER 1");
        drawSide(g, false, i2, ok2, mode == GameMode.VS_CPU ? "COMPUTER" : "PLAYER 2");
        drawGrid(g);

        if (mode != GameMode.VIEW) {
            if (ready() && (tick / 20) % 2 == 0) {
                g.setFont(UI.font(26));
                UI.outlineCenter(g, "START BATTLE", W / 2, 490, new Color(143, 220, 221), Color.BLACK, 2);
                g.setFont(UI.font(12));
                g.setColor(Color.WHITE);
                UI.centerText(g, "PRESS ENTER", W / 2, 508);
            } else if (!ready()) {
                g.setFont(UI.font(13));
                g.setColor(new Color(210, 210, 230));
                UI.centerText(g, ok1 && mode == GameMode.VS_CPU ? "COMPUTER IS CHOOSING..." : "SELECT YOUR FIGHTER", W / 2, 490);
            }
            if (lockedMsg > 0) {
                g.setFont(UI.font(15));
                UI.outlineCenter(g, "LOCKED  -  CLEAR ADVENTURE CHAPTERS TO UNLOCK", W / 2, 468, new Color(255, 120, 100),
                        Color.BLACK, 2);
            }
            g.setFont(UI.font(12));
            g.setColor(new Color(255, 140, 140));
            g.drawString("P1:  W A S D  MOVE   F  OK   R  BACK", 26, 526);
            g.setColor(new Color(140, 180, 255));
            String t2 = mode == GameMode.VS_CPU ? "P2:  CONTROLLED BY COMPUTER"
                    : "P2:  ARROWS  MOVE   ENTER / , / NUM1  OK   BACKSPACE / M  BACK";
            g.drawString(t2, W - 26 - g.getFontMetrics().stringWidth(t2), 526);
        }
    }

    private void drawGrid(Graphics2D g) {
        for (int i = 0; i < total; i++) {
            int cx = GX + (i % COLS) * (CELL + GAP);
            int cy = GY + (i / COLS) * (CELL + GAP);
            g.setColor(new Color(7, 37, 37));
            g.fillRoundRect(cx, cy, CELL, CELL, 10, 10);
            if (i < roster.size()) {
                FighterRenderer.drawPortrait(g, roster.get(i), cx, cy, CELL, CELL);
                if (locked(i)) {
                    g.setColor(new Color(0, 0, 0, 175));
                    g.fillRect(cx, cy, CELL, CELL);
                    g.setColor(new Color(226, 246, 246));
                    g.fillRoundRect(cx + CELL / 2 - 16, cy + 34, 32, 26, 6, 6);
                    g.setStroke(new BasicStroke(5));
                    g.drawArc(cx + CELL / 2 - 10, cy + 14, 20, 28, 0, 180);
                    g.setColor(new Color(13, 61, 63));
                    g.fillOval(cx + CELL / 2 - 3, cy + 42, 6, 6);
                    g.setStroke(new BasicStroke(1));
                }
            } else {
                g.setFont(UI.font(64));
                g.setColor(new Color(143, 220, 221));
                UI.centerText(g, "?", cx + CELL / 2, cy + 68);
            }
            g.setColor(new Color(0, 0, 0, 170));
            g.fillRect(cx, cy + CELL - 18, CELL, 18);
            String lbl = i < roster.size() ? roster.get(i).name : "RANDOM";
            g.setColor(Color.WHITE);
            UI.fitCenter(g, lbl, cx + CELL / 2, cy + CELL - 5, CELL - 6, 11);
            g.setColor(new Color(226, 246, 246, 70));
            g.setStroke(new BasicStroke(2));
            g.drawRoundRect(cx, cy, CELL, CELL, 10, 10);
        }
        // bingkai pilihan: merah = Player 1, biru = Player 2 (keduanya terlihat bersamaan)
        ring(g, i1, new Color(32, 145, 148), ok1, 0);
        ring(g, i2, new Color(224, 234, 237), ok2 || (mode == GameMode.VS_CPU && cpuRoll > 0), i1 == i2 ? 7 : 0);
        g.setStroke(new BasicStroke(1));
    }

    private void ring(Graphics2D g, int idx, Color c, boolean confirmed, int inset) {
        int cx = GX + (idx % COLS) * (CELL + GAP);
        int cy = GY + (idx / COLS) * (CELL + GAP);
        double a = confirmed ? 1.0 : 0.65 + 0.35 * Math.sin(tick * 0.2);
        int x = cx - 3 + inset, y = cy - 3 + inset, s = CELL + 6 - 2 * inset;
        g.setStroke(new BasicStroke(11));
        g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (a * 60)));
        g.drawRoundRect(x, y, s, s, 18, 18);
        g.setStroke(new BasicStroke(5));
        g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (a * 255)));
        g.drawRoundRect(x, y, s, s, 18, 18);
    }

    private void drawSide(Graphics2D g, boolean left, int idx, boolean ok, String title) {
        Color main = left ? new Color(31, 139, 141) : new Color(206, 216, 218);
        int x = left ? 20 : 650, y = 92, w = 290, h = 408;
        int[] xs = left ? new int[]{x, x + w, x + w - 26, x} : new int[]{x, x + w, x + w, x + 26};
        Polygon poly = new Polygon(xs, new int[]{y, y, y + h, y + h}, 4);
        g.setPaint(new GradientPaint(0, y, main.darker().darker(), 0, y + h, new Color(4, 23, 23)));
        g.fill(poly);
        g.setColor(main);
        g.setStroke(new BasicStroke(4));
        g.draw(poly);
        g.setColor(main);
        g.fillRect(x, y, w, 32);
        g.setFont(UI.font(20));
        g.setColor(Color.WHITE);
        UI.centerText(g, title, x + w / 2, y + 24);

        int cx = x + w / 2;
        String name;
        if (idx == randomIdx) {
            g.setFont(UI.font(150));
            g.setColor(new Color(143, 220, 221));
            UI.centerText(g, "?", cx, 300);
            name = "RANDOM";
        } else {
            CharacterData d = roster.get(idx);
            Fighter f = (left ? pv1 : pv2)[idx];
            f.state = ok ? Fighter.State.VICTORY : Fighter.State.IDLE;
            if (mode != GameMode.VIEW && locked(idx) && left) {
                // karakter terkunci ditampilkan sebagai siluet
                g.setFont(UI.font(110));
                g.setColor(new Color(226, 246, 246, 50));
                UI.centerText(g, "?", cx, 300);
                g.setFont(UI.font(15));
                g.setColor(new Color(255, 120, 100));
                UI.centerText(g, "LOCKED", cx, 330);
            } else {
                FighterRenderer.drawScaled(g, f, tick, cx, 352, 1.7);
            }
            name = d.name;
            g.setFont(UI.font(12));
            g.setColor(new Color(210, 210, 225));
            UI.centerText(g, d.noSkills ? "Skill segera hadir" : d.skill1Name + "  /  " + d.skill2Name + (!d.skill3Name.isEmpty() ? "  /  " + d.skill3Name : ""), cx, 406);
            int sx = left ? x + 24 : x + 38;
            stat(g, "POWER", d.power, sx, 428, main);
            stat(g, "SPEED", d.speed, sx, 448, main);
            stat(g, "TECHNIQUE", d.technique, sx, 468, main);
            stat(g, "DEFENSE", d.defense, sx, 488, main);
        }
        UI.fitOutlineCenter(g, name, cx, 388, 268, 34, Color.WHITE, main.darker(), 3);
        g.setStroke(new BasicStroke(1));
    }

    private void stat(Graphics2D g, String label, int val, int x, int y, Color c) {
        g.setFont(UI.font(12));
        g.setColor(Color.WHITE);
        g.drawString(label, x, y);
        for (int i = 0; i < 10; i++) {
            g.setColor(i < val ? c.brighter() : new Color(226, 246, 246, 40));
            g.fillRect(x + 96 + i * 14, y - 10, 11, 11);
        }
    }
}
