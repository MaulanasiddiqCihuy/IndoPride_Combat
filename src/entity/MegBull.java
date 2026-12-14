package entity;

import assets.HdSprites;
import java.awt.Graphics2D;

/** Skill 1 Megachan: asap muncul dari bawah musuh, banteng keluar dan menyeruduk 3 kali lalu menghilang. */
public class MegBull extends Projectile {
    private static final String ID = "megachan";
    private final Fighter foe;
    private final int dirToFoe;
    private double bx;
    private int t, rams, pause, phase;          // phase 0 = muncul, 1 = berlari, 2 = menyeruduk, 3 = menghilang
    private int phaseT;
    private boolean faceRight;
    private final Puffs smoke = new Puffs();
    private final double foeSmokeX;

    public MegBull(Fighter owner, Fighter foe) {
        super(owner.x, Fighter.GROUND_Y, 0, 0, owner);
        this.foe = foe;
        this.dirToFoe = foe.x >= owner.x ? 1 : -1;
        this.foeSmokeX = foe.x;
        this.bx = Math.max(60, Math.min(Fighter.ARENA_W - 60, foe.x - dirToFoe * 230));
        faceRight = dirToFoe > 0;
    }

    @Override
    public void update(Fighter target) {
        t++;
        if (t < 40 && t % 3 == 0) {                            // asap di bawah musuh & di tempat banteng muncul
            smoke.add(foeSmokeX, Fighter.GROUND_Y, 5, 3, 22, 205);
            smoke.add(bx, Fighter.GROUND_Y, 5, 3, 26, 205);
        }
        phaseT++;
        switch (phase) {
            case 0:
                if (phaseT >= 28) {
                    phase = 1;
                    phaseT = 0;
                }
                break;
            case 1: {
                double d = target.x - bx;
                faceRight = d > 0;
                bx += Math.signum(d) * 10.5;
                if (t % 3 == 0) smoke.add(bx - (faceRight ? 26 : -26), Fighter.GROUND_Y, 1, 1.2, 12, 175);
                if (Math.abs(d) < 46) {                          // seruduk!
                    rams++;
                    phase = 2;
                    phaseT = 0;
                    int dir = faceRight ? 1 : -1;
                    boolean last = rams == 3;
                    if (target.takeHit(last ? 18 : 13, dir, last ? 19 : 15, 24)) target.stun(18);
                    smoke.add(target.x, Fighter.GROUND_Y, 8, 4, 22, 200);
                }
                break;
            }
            case 2:
                if (phaseT >= 16) {
                    phaseT = 0;
                    phase = rams >= 3 ? 3 : 1;
                    if (phase == 3) smoke.add(bx, Fighter.GROUND_Y, 14, 4, 30, 205);
                }
                break;
            default:
                if (phaseT >= 34 && smoke.isEmpty()) alive = false;
                if (phaseT > 80) alive = false;
        }
        smoke.update();
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        smoke.draw(g);
        boolean flip = !faceRight;                              // gambar banteng menghadap kanan
        if (phase == 0) {
            double k = Math.min(1.0, phaseT / 26.0);
            HdSprites.draw(g, ID, "bull_big", bx, Fighter.GROUND_Y + 40 * (1 - k), flip, 0.75 + 0.75 * k, 0.75 + 0.75 * k, 0, (float) Math.min(1.0, k * 1.6));
        } else if (phase == 1) {
            HdSprites.draw(g, ID, "bull_" + (int) ((tick / 3) % 12), bx, Fighter.GROUND_Y + 4, flip, 1.5, 1.5, 0, 1f);
        } else if (phase == 2) {
            HdSprites.draw(g, ID, "bull_" + (4 + (int) ((tick / 3) % 3)), bx, Fighter.GROUND_Y + 4, flip, 1.5, 1.5, 0, 1f);
        } else {
            HdSprites.draw(g, ID, "bull_" + (int) ((tick / 3) % 12), bx, Fighter.GROUND_Y + 4, flip, 1.5, 1.5, 0, Math.max(0f, 1f - phaseT / 16f));
        }
    }
}
