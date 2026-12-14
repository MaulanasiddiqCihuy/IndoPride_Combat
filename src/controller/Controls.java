package controller;


/** Kumpulan "niat" satu pemain pada satu frame (dari keyboard atau dari AI). */
public class Controls {
    public boolean left, right, jump, crouch, attack, skill1, skill2, skill3, block, run, kick;
    /** Sumbu analog -1..1 (0 = pakai keyboard biasa). Mengatur kecepatan jalan secara proporsional. */
    public double axis;

    public void reset() {
        left = right = jump = crouch = attack = skill1 = skill2 = skill3 = block = run = kick = false;
        axis = 0;
    }
}
