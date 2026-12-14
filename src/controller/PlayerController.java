package controller;

import model.Keymap;

/** Pemetaan tombol keyboard -> Controls untuk satu pemain (membaca model.Keymap, bisa diganti di Settings). */
public class PlayerController {
    private final InputHandler in;
    private final int player;

    private PlayerController(InputHandler in, int player) {
        this.in = in;
        this.player = player;
    }

    /** Player 1 (bawaan): W A S D, F = serang, X = tendang, G/H/T = skill, R = block, SHIFT = lari/dash. */
    public static PlayerController player1(InputHandler in) {
        return new PlayerController(in, 0);
    }

    /** Player 2 (bawaan): panah + NumPad (atau , . / ; M ' CTRL untuk laptop tanpa NumPad). */
    public static PlayerController player2(InputHandler in) {
        return new PlayerController(in, 1);
    }

    private boolean down(int action) {
        return in.isDown(Keymap.codes(player, action));
    }

    public void fill(Controls c) {
        c.left = down(Keymap.LEFT);
        c.right = down(Keymap.RIGHT);
        c.jump = down(Keymap.JUMP);
        c.crouch = down(Keymap.CROUCH);
        c.attack = down(Keymap.ATTACK);
        c.skill1 = down(Keymap.SKILL1);
        c.skill2 = down(Keymap.SKILL2);
        c.skill3 = down(Keymap.SKILL3);
        c.block = down(Keymap.BLOCK);
        c.run = down(Keymap.RUN);
        c.kick = down(Keymap.KICK);
    }
}
