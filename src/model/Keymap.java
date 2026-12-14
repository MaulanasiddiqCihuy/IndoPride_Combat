package model;

import util.AppLog;
import java.awt.event.KeyEvent;
import java.util.Properties;

/** Pemetaan tombol keyboard per pemain (bisa diganti di Settings). */
public final class Keymap {
    public static final int LEFT = 0, RIGHT = 1, JUMP = 2, CROUCH = 3, ATTACK = 4, KICK = 5,
            SKILL1 = 6, SKILL2 = 7, SKILL3 = 8, BLOCK = 9, RUN = 10;
    public static final int N = 11;
    public static final String[] LABEL = {"KIRI", "KANAN", "LOMPAT", "JONGKOK", "SERANG", "TENDANG",
            "SKILL 1", "SKILL 2", "SKILL 3", "BLOCK", "LARI / DASH"};

    private static final int[][] DEFAULT = {
        {KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_W, KeyEvent.VK_S, KeyEvent.VK_F, KeyEvent.VK_X,
            KeyEvent.VK_G, KeyEvent.VK_H, KeyEvent.VK_T, KeyEvent.VK_R, KeyEvent.VK_SHIFT},
        {KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_NUMPAD1, KeyEvent.VK_NUMPAD6,
            KeyEvent.VK_NUMPAD2, KeyEvent.VK_NUMPAD3, KeyEvent.VK_NUMPAD5, KeyEvent.VK_NUMPAD4, KeyEvent.VK_NUMPAD0}
    };
    /** Tombol cadangan Player 2 (laptop tanpa NumPad); aktif selama tombol aksi itu belum diganti. */
    private static final int[][] ALT_P2 = new int[N][];

    static {
        ALT_P2[ATTACK] = new int[]{KeyEvent.VK_COMMA};
        ALT_P2[KICK] = new int[]{KeyEvent.VK_QUOTE};
        ALT_P2[SKILL1] = new int[]{KeyEvent.VK_PERIOD};
        ALT_P2[SKILL2] = new int[]{KeyEvent.VK_SLASH};
        ALT_P2[SKILL3] = new int[]{KeyEvent.VK_SEMICOLON};
        ALT_P2[BLOCK] = new int[]{KeyEvent.VK_M};
        ALT_P2[RUN] = new int[]{KeyEvent.VK_CONTROL};
    }

    private static final int[][] keys = new int[2][N];

    static {
        reset(0);
        reset(1);
    }

    private Keymap() {
    }

    public static int get(int player, int action) {
        return keys[player][action];
    }

    public static void set(int player, int action, int code) {
        keys[player][action] = code;
    }

    public static void reset(int player) {
        System.arraycopy(DEFAULT[player], 0, keys[player], 0, N);
    }

    /** Semua kode tombol yang memicu aksi ini (tombol utama + cadangan P2 bila belum diganti). */
    public static int[] codes(int player, int action) {
        int main = keys[player][action];
        if (player == 1 && ALT_P2[action] != null && main == DEFAULT[1][action]) {
            int[] r = new int[1 + ALT_P2[action].length];
            r[0] = main;
            System.arraycopy(ALT_P2[action], 0, r, 1, ALT_P2[action].length);
            return r;
        }
        return new int[]{main};
    }

    public static String name(int code) {
        return KeyEvent.getKeyText(code).toUpperCase();
    }

    public static void load(Properties p) {
        for (int pl = 0; pl < 2; pl++) {
            for (int i = 0; i < N; i++) {
                try {
                    String v = p.getProperty("key." + pl + "." + i);
                    if (v != null) keys[pl][i] = Integer.parseInt(v.trim());
                } catch (Exception e) {
                    AppLog.warn("Pengaturan tombol tidak valid, memakai nilai bawaan", e);
                }
            }
        }
    }

    public static void store(Properties p) {
        for (int pl = 0; pl < 2; pl++) {
            for (int i = 0; i < N; i++) p.setProperty("key." + pl + "." + i, String.valueOf(keys[pl][i]));
        }
    }
}
