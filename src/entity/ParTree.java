package entity;

import assets.HdSprites;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/** Skill 1 PARORO: pohon sawit tumbuh, buah sawit jatuh saat musuh mendekat dan meledak bila mengenai musuh. */
public class ParTree extends Projectile {
    private static final String ID = "paroro";
    private static final int GROW = 78, BOOM_T = 5;
    private final double tx, dmg;
    private final double treeH, k;                 // tinggi pohon dan pengali ukuran frame pohon 8-11 dan buah
    private final double kGrow;                    // pengali frame tumbuh 0-7 (skala gambarnya beda dari 8-11)
    private final double hangY;                     // tinggi buah menggantung
    private double fy, fvy;
    private int t, state, st;          // state 0 = tumbuh/menggantung, 1 = jatuh, 2 = diam di tanah, 3 = meledak
    private int landT;
    private double fx;

    public ParTree(Fighter owner, Fighter foe, double dmg) {
        super(owner.x, Fighter.GROUND_Y, 0, 0, owner);
        int dir = foe.x >= owner.x ? 1 : -1;
        this.tx = Math.max(90, Math.min(Fighter.ARENA_W - 90, owner.x + dir * 190));
        this.fx = tx + 6;
        this.dmg = dmg;
        // ATRIBUSI AI (Claude): ukuran pohon mengikuti tinggi karakter (lihat SkillTuning), bukan ukuran bawaan gambar.
        this.treeH = SkillTuning.TREE_HEIGHT * owner.data.bodyH * Fighter.VK;
        this.k = HdSprites.fitFactor(ID, "fx_tree_11", treeH);
        this.kGrow = HdSprites.fitFactor(ID, "fx_tree_11w", treeH);
        this.hangY = Fighter.GROUND_Y - treeH * SkillTuning.FRUIT_Y;
        this.fy = hangY;
    }

    private Rectangle2D.Double fruitBox() {
        double s = Math.max(0.5, Math.min(1.5, k * SkillTuning.FRUIT_FALL));
        return new Rectangle2D.Double(fx - 24 * s, fy - 50 * s, 48 * s, 54 * s);
    }

    private void explode(Fighter target) {
        state = 3;
        st = 0;
        var hb = target.hurtbox();
        if (Math.abs(target.x - fx) < 130 && hb.getMaxY() > Fighter.GROUND_Y - 150 - (fy < Fighter.GROUND_Y - 60 ? 160 : 0)) {
            int d = target.x >= fx ? 1 : -1;
            if (target.takeHit(dmg * 2.1, d, 12, 36)) target.stun(36);
        }
        fy = Math.min(fy, Fighter.GROUND_Y);
    }

    @Override
    public void update(Fighter target) {
        t++;
        if (state == 0 && t > GROW + 8 && Math.abs(target.x - tx) < 170) {
            state = 1;
            fvy = 0;
        }
        if (state == 1) {
            fvy += 0.65;
            fy += fvy;
            if (logic.Collision.overlaps(fruitBox(), target.hurtbox())) {
                explode(target);
            } else if (fy >= Fighter.GROUND_Y) {
                fy = Fighter.GROUND_Y;
                state = 2;
                landT = 0;
            }
        } else if (state == 2) {
            landT++;
            Rectangle2D.Double b = fruitBox();
            b.x -= 8;
            b.width += 16;
            if (logic.Collision.overlaps(b, target.hurtbox())) explode(target);
        } else if (state == 3) {
            st++;
            if (st > 8 * BOOM_T + 40) alive = false;
        }
        if (t > 720) alive = false;
    }

    @Override
    public void draw(Graphics2D g, long tick) {
        float fade = t > 690 ? Math.max(0f, (720 - t) / 30f) : (state == 3 && st > 8 * BOOM_T) ? Math.max(0f, 1f - (st - 8 * BOOM_T) / 40f) : 1f;
        int ti = Math.min(11, t / (GROW / 12));
        if (ti == 4 || ti == 5) ti = 3;              // frame 4-5 lebih tinggi dari frame 6-7, dilewati
        HdSprites.drawGrounded(g, ID, "fx_tree_" + ti, tx + SkillTuning.TREE_DX, Fighter.GROUND_Y + SkillTuning.TREE_DY, false, ti < 8 ? kGrow : k, 0, fade);
        if (t < GROW) return;
        double hang = k * SkillTuning.FRUIT_HANG;
        double fall = k * SkillTuning.FRUIT_FALL;
        double boom = k * SkillTuning.FRUIT_BOOM;
        if (state == 0) {
            double sway = Math.sin(tick * 0.12) * 1.5;
            HdSprites.draw(g, ID, "fx_fall_0", fx + sway, hangY, false, hang, hang, Math.sin(tick * 0.1) * 0.05, fade);
        } else if (state == 1) {
            int fr = Math.min(3, (int) (fvy / 4));
            HdSprites.draw(g, ID, "fx_fall_" + fr, fx, fy, false, fall, fall, fvy * 0.02, fade);
        } else if (state == 2) {
            int fr = landT < 5 ? 4 : landT < 10 ? 5 : 6;
            HdSprites.draw(g, ID, "fx_fall_" + fr, fx, Fighter.GROUND_Y + 2, false, fall, fall, 0, fade);
        } else {
            int fr = Math.min(7, st / BOOM_T);
            HdSprites.draw(g, ID, "fx_boom_" + fr, fx, Math.min(fy, Fighter.GROUND_Y) + 6, false, boom, boom, 0, fade);
        }
    }
}
