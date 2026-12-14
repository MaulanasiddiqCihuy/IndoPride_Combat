package ui;

import controller.InputHandler;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import main.Main;
import model.I18n;
import model.Keymap;
import model.Progress;
import model.Settings;

/** Pengaturan: kesulitan AI, volume musik/efek/suara skill, bahasa, dan penggantian tombol keyboard tiap pemain. */
public class SettingsPanel extends ScreenPanel {
    private final InputHandler in;
    private String msg = "";
    private int msgTimer;
    private int sel;
    private int editPlayer = -1;          // -1 = menu utama pengaturan, 0/1 = daftar tombol pemain
    private int keySel;
    private boolean listening;
    private static final int ROWS = 7, RX = 90, RW = 780, RY0 = 118, RGAP = 52, RH = 44;

    public SettingsPanel(InputHandler in) {
        this.in = in;
        backAction = this::goBack;
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                var p = toLogical(e.getPoint());
                int n = editPlayer < 0 ? ROWS : Keymap.N;
                for (int i = 0; i < n; i++) {
                    int y = editPlayer < 0 ? RY0 + i * RGAP : 104 + i * 38;
                    int h = editPlayer < 0 ? RH : 34;
                    if (p.x >= RX && p.x <= RX + RW && p.y >= y && p.y <= y + h) {
                        if (editPlayer < 0) {
                            sel = i;
                            if (i >= 5) open(i - 5);
                            else change(p.x > RX + RW * 0.72 ? 1 : p.x < RX + RW * 0.45 ? 0 : (p.x > RX + RW * 0.6 ? 1 : -1));
                        } else {
                            keySel = i;
                            startListen();
                        }
                    }
                }
            }
        });
    }

    @Override
    public void onShow() {
        super.onShow();
        editPlayer = -1;
        listening = false;
    }

    private void goBack() {
        if (editPlayer >= 0) {
            editPlayer = -1;
            listening = false;
        } else {
            Settings.save();
            Main.showMenu();
        }
    }

    private void open(int player) {
        editPlayer = player;
        keySel = 0;
        listening = false;
    }

    private void startListen() {
        listening = true;
        in.takeLastKey();
    }

    /** d = -1 kurangi, +1 tambah, 0 = abaikan. */
    private void change(int d) {
        if (d == 0) return;
        switch (sel) {
            case 0: Settings.aiLevel = (Settings.aiLevel + d + 4) % 4; break;
            case 1: Settings.musicVol = Math.max(0, Math.min(10, Settings.musicVol + d)); Settings.apply(); break;
            case 2: Settings.sfxVol = Math.max(0, Math.min(10, Settings.sfxVol + d)); Settings.apply(); assets.Sfx.play("hit"); break;
                case 3: Settings.voiceVol = Math.max(0, Math.min(10, Settings.voiceVol + d)); Settings.apply(); assets.Sfx.voice(this, "skill1"); break;
            case 4: Settings.lang = 1 - Settings.lang; break;
            default: break;
        }
         Settings.save();
    }

    @Override
    protected void update() {
        if (msgTimer > 0) msgTimer--;
        if (editPlayer >= 0) {
            updateKeys();
            return;
        }
        if (in.wasPressed(KeyEvent.VK_ESCAPE, KeyEvent.VK_R)) {
            goBack();
            return;
        }
        if (in.wasPressed(KeyEvent.VK_W, KeyEvent.VK_UP)) sel = (sel + ROWS - 1) % ROWS;
        if (in.wasPressed(KeyEvent.VK_S, KeyEvent.VK_DOWN)) sel = (sel + 1) % ROWS;
        if (in.wasPressed(KeyEvent.VK_A, KeyEvent.VK_LEFT)) change(-1);
        if (in.wasPressed(KeyEvent.VK_D, KeyEvent.VK_RIGHT)) change(1);
        if (in.wasPressed(KeyEvent.VK_ENTER, KeyEvent.VK_F)) {
            if (sel >= 5) open(sel - 5);
            else if (sel == 4) change(1);
        }
        if (model.Account.isDeveloper()) {
            in.wasPressed(KeyEvent.VK_X);   // developer tidak punya progres untuk direset
        } else {
            in.wasPressed(KeyEvent.VK_U);   // cheat "buka semua" hanya untuk developer
        }
        if (model.Account.isDeveloper() && in.wasPressed(KeyEvent.VK_U)) {
            Progress.unlockAll();
            msg = "SEMUA KARAKTER TERBUKA";
            msgTimer = 150;
        }
        if (!model.Account.isDeveloper() && in.wasPressed(KeyEvent.VK_X)) {
            Progress.reset();
            msg = "PROGRES PETUALANGAN DIRESET";
            msgTimer = 150;
        }
    }

    private void updateKeys() {
        if (listening) {
            int k = in.takeLastKey();
            if (k == -1) return;
            if (k != KeyEvent.VK_ESCAPE) {
                Keymap.set(editPlayer, keySel, k);
                Settings.save();
            }
            listening = false;
            in.clearPressed();
            return;
        }
        if (in.wasPressed(KeyEvent.VK_ESCAPE, KeyEvent.VK_BACK_SPACE)) {
            goBack();
            return;
        }
        if (in.wasPressed(KeyEvent.VK_W, KeyEvent.VK_UP)) keySel = (keySel + Keymap.N - 1) % Keymap.N;
        if (in.wasPressed(KeyEvent.VK_S, KeyEvent.VK_DOWN)) keySel = (keySel + 1) % Keymap.N;
        if (in.wasPressed(KeyEvent.VK_ENTER, KeyEvent.VK_F)) startListen();
        if (in.wasPressed(KeyEvent.VK_R)) {
            Keymap.reset(editPlayer);
            Settings.save();
        }
    }

    @Override
    protected void draw(Graphics2D g) {
        UI.arcadeBackground(g, tick);
        g.setFont(UI.font(40));
        UI.outlineCenter(g, "SETTINGS", W / 2, 62, new Color(143, 220, 221), Color.BLACK, 3);
        if (editPlayer >= 0) {
            drawKeys(g);
            return;
        }
        String[] labels = {"KESULITAN KOMPUTER", "VOLUME MUSIK", "VOLUME EFEK", "VOLUME SUARA SKILL", "BAHASA", "ATUR TOMBOL PEMAIN 1", "ATUR TOMBOL PEMAIN 2"};
        for (int i = 0; i < ROWS; i++) {
            int y = RY0 + i * RGAP;
            boolean on = i == sel;
            g.setColor(on ? new Color(14, 63, 65, 240) : new Color(6, 33, 33, 215));
            g.fillRoundRect(RX, y, RW, RH, 14, 14);
            g.setColor(on ? new Color(143, 220, 221) : new Color(226, 246, 246, 60));
            g.setStroke(new BasicStroke(on ? 3 : 1.5f));
            g.drawRoundRect(RX, y, RW, RH, 14, 14);
            g.setFont(UI.font(18));
            g.setColor(Color.WHITE);
            g.drawString(I18n.t(labels[i]), RX + 22, y + 29);
            int cx = RX + RW - 250;
            if (i == 0) {
                g.setColor(new Color(143, 220, 221));
                UI.centerText(g, "<   " + I18n.t(new String[]{"MUDAH", "SEDANG", "SULIT", "AHLI"}[Settings.aiLevel]) + "   >", cx + 90, y + 29);
            } else if (i <= 3) {
                int v = i == 1 ? Settings.musicVol : i == 2 ? Settings.sfxVol : Settings.voiceVol;
                for (int k = 0; k < 10; k++) {
                    g.setColor(k < v ? new Color(90, 200, 255) : new Color(19, 83, 85));
                    g.fillRoundRect(cx + k * 19, y + 12, 15, 20, 4, 4);
                }
                g.setFont(UI.font(13));
                g.setColor(Color.WHITE);
                g.drawString(v * 10 + "%", cx + 200, y + 28);
            } else if (i == 4) {
                g.setColor(new Color(143, 220, 221));
                UI.centerText(g, "<   " + I18n.t("Bahasa Indonesia".equals("") ? "" : (Settings.lang == 0 ? "Bahasa Indonesia" : "English")) + "   >", cx + 90, y + 29);
            } else {
                g.setColor(new Color(150, 215, 255));
                UI.centerText(g, "[ ENTER ]", cx + 90, y + 29);
            }
        }
        g.setFont(UI.font(12));
        g.setColor(new Color(205, 210, 232));
        UI.fitCenter(g, model.Account.isDeveloper()
                ? "W/S : PILIH    A/D : UBAH    ENTER : BUKA    ESC : KEMBALI"
                : "W/S : PILIH    A/D : UBAH    ENTER : BUKA    ESC : KEMBALI    X : RESET PETUALANGAN", W / 2, 520, 900, 12);
        if (msgTimer > 0) {
            g.setFont(UI.font(16));
            UI.outlineCenter(g, msg, W / 2, 104, new Color(143, 220, 221), Color.BLACK, 2);
        }
    }

    private void drawKeys(Graphics2D g) {
        g.setFont(UI.font(20));
        UI.outlineCenter(g, editPlayer == 0 ? "TOMBOL PEMAIN 1" : "TOMBOL PEMAIN 2", W / 2, 96, editPlayer == 0 ? new Color(255, 110, 100) : new Color(120, 170, 255), Color.BLACK, 2);
        for (int i = 0; i < Keymap.N; i++) {
            int y = 104 + i * 38 + 16;
            boolean on = i == keySel;
            g.setColor(on ? new Color(14, 63, 65, 240) : new Color(6, 33, 33, 215));
            g.fillRoundRect(RX, y, RW, 34, 12, 12);
            g.setColor(on ? new Color(143, 220, 221) : new Color(226, 246, 246, 50));
            g.setStroke(new BasicStroke(on ? 3 : 1));
            g.drawRoundRect(RX, y, RW, 34, 12, 12);
            g.setFont(UI.font(16));
            g.setColor(Color.WHITE);
            g.drawString(I18n.t(Keymap.LABEL[i]), RX + 20, y + 23);
            g.setColor(new Color(143, 220, 221));
            String k = (on && listening) ? "..." : Keymap.name(Keymap.get(editPlayer, i));
            UI.centerText(g, k, RX + RW - 200, y + 23);
        }
        g.setFont(UI.font(12));
        g.setColor(new Color(205, 210, 232));
        UI.centerText(g, listening ? "TEKAN TOMBOL BARU...  (ESC batal)" : "W/S : PILIH    ENTER : GANTI TOMBOL    R : KEMBALIKAN BAWAAN    ESC : KEMBALI", W / 2, 528);
    }
}
