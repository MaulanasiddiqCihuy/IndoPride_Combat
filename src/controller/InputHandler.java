package controller;

import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.util.HashSet;
import java.util.Set;

/**
 * Membaca keyboard secara global. Bisa mendeteksi banyak tombol sekaligus.
 * isDown()     : tombol sedang ditahan.
 * wasPressed() : tombol baru ditekan (hanya true sekali per penekanan).
 */
public class InputHandler implements KeyEventDispatcher {
    private final Set<Integer> down = new HashSet<>();
    private final Set<Integer> pressed = new HashSet<>();
    private int lastKey = -1;     // tombol terakhir yang ditekan (untuk menu ganti tombol)

    public InputHandler() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(this);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int code = e.getKeyCode();
        if (e.getID() == KeyEvent.KEY_PRESSED) {
            if (down.add(code)) {
                pressed.add(code);
                lastKey = code;
            }
        } else if (e.getID() == KeyEvent.KEY_RELEASED) {
            down.remove(code);
        }
        return false;
    }

    public boolean isDown(int... keys) {
        for (int k : keys) {
            if (down.contains(k)) return true;
        }
        return false;
    }

    public boolean wasPressed(int... keys) {
        boolean result = false;
        for (int k : keys) {
            if (pressed.remove(k)) result = true;
        }
        return result;
    }

    /** Mengambil tombol terakhir yang ditekan (lalu dikosongkan). -1 jika belum ada. */
    public int takeLastKey() {
        int k = lastKey;
        lastKey = -1;
        return k;
    }

    public void clearPressed() {
        pressed.clear();
    }

    public void clearAll() {
        down.clear();
        pressed.clear();
        lastKey = -1;
    }
}
