package entity;

import controller.Controls;
import java.util.List;
import java.util.Random;

/**
 * AI sederhana lawan komputer. Menghasilkan Controls seperti halnya keyboard.
 * Level 0 = mudah, 1 = normal, 2 = sulit (reaksi blok/lompat lebih sering).
 */
public class AIController {

    private enum Plan { HOLD, APPROACH, RETREAT, BLOCK, ATTACK }

    private final Random rnd = new Random();
    private Plan plan = Plan.APPROACH;
    private int planFrames, reactFrames, reactCd;

    /** Musuh tikus: tidak punya skill energi (hanya pukul), bos boleh memakai skill dash (tongkat). */
    public boolean allowSkill1 = true, allowSkill2 = true;

    public void configure(boolean skill1, boolean skill2) {
        allowSkill1 = skill1;
        allowSkill2 = skill2;
    }

    public void reset() {
        plan = Plan.APPROACH;
        planFrames = 0;
        reactFrames = 0;
        reactCd = 0;
    }

    public void think(Controls c, Fighter me, Fighter opp, List<Projectile> shots, int level) {
        c.reset();
        if (me.state == Fighter.State.DEFEAT || me.state == Fighter.State.VICTORY) return;

        double dist = Math.abs(opp.x - me.x);
        boolean oppRight = opp.x > me.x;
        double react = 0.01 + level * 0.03;
        double atkRange = me.data.reach + 6;

        if (reactCd > 0) reactCd--;
        if (reactFrames > 0) {
            reactFrames--;
            c.block = true;
            return;
        }

        // 1. Menghindari bola energi: lompat atau block
        if (reactCd == 0) {
            for (Projectile p : shots) {
                if (!p.alive || p.owner == me) continue;
                double d = Math.abs(p.x - me.x);
                boolean coming = (p.vx > 0) == (me.x > p.x);
                if (coming && d < 240 && rnd.nextDouble() < react * 2) {
                    reactCd = 45;
                    if (rnd.nextBoolean() && me.onGround()) {
                        c.jump = true;
                    } else {
                        reactFrames = (int) (d / 9.5) + 6;
                        c.block = true;
                        return;
                    }
                    break;
                }
            }
        }

        // 2. Block ketika lawan menyerang dari dekat
        if (dist < 90 && (opp.state == Fighter.State.ATTACK || opp.state == Fighter.State.SKILL2)
                && rnd.nextDouble() < react * 3) {
            reactFrames = 14;
            reactCd = 20;
            c.block = true;
            return;
        }

        // 3. Pilih rencana baru setiap beberapa frame
        if (--planFrames <= 0) {
            double r = rnd.nextDouble();
            if (dist > 160) {
                plan = r < 0.85 ? Plan.APPROACH : Plan.HOLD;
            } else if (dist > 70) {
                plan = r < 0.55 ? Plan.APPROACH : (r < 0.75 ? Plan.ATTACK : (r < 0.9 ? Plan.HOLD : Plan.RETREAT));
            } else if (me.data.ratKind == 1) {
                // tikus kroco: tidak terus-menerus memukul, sering ragu / mundur (lebih adil untuk pemain)
                plan = r < 0.38 ? Plan.ATTACK : (r < 0.58 ? Plan.RETREAT : (r < 0.68 ? Plan.BLOCK : Plan.HOLD));
            } else {
                plan = r < 0.55 ? Plan.ATTACK : (r < 0.72 ? Plan.RETREAT : (r < 0.85 ? Plan.BLOCK : Plan.HOLD));
            }
            planFrames = 14 + rnd.nextInt(20) - level * 3;
        }

        switch (plan) {
            case APPROACH:
                if (dist > 55) {
                    c.right = oppRight;
                    c.left = !oppRight;
                }
                break;
            case RETREAT:
                c.right = !oppRight;
                c.left = oppRight;
                if (me.x < 90 || me.x > Fighter.ARENA_W - 90) {   // terpojok -> lompat & maju lagi
                    c.jump = true;
                    plan = Plan.APPROACH;
                }
                break;
            case BLOCK:
                c.block = true;
                break;
            case ATTACK:
                if (dist < atkRange) {
                    c.attack = true;
                } else {
                    c.right = oppRight;
                    c.left = !oppRight;
                }
                break;
            default:
                break;
        }

        // 4. Skill kalau memungkinkan
        if (allowSkill1 && me.sk1Cd == 0 && dist > 190 && rnd.nextDouble() < 0.015 + level * 0.01) c.skill1 = true;
        if (allowSkill2 && me.sk2Cd == 0 && dist > 55 && dist < 120 + (atkRange - 70)
                && rnd.nextDouble() < 0.03) c.skill2 = true;
        if (me.data.hd && dist < me.data.reach + 14 && rnd.nextDouble() < 0.02) c.kick = true;     // tendangan (X)
        if (me.giantTime > 0 && opp.onGround() && c.attack) {     // Dr T1rt4 fase 3: musuh di tanah harus ditendang
            c.attack = false;
            c.kick = me.energy >= 1;
        }
        if (me.data.skillSet.equals("dr") || me.data.skillSet.equals("kd")) {
            boolean dr = me.data.skillSet.equals("dr");
            c.skill1 = c.skill2 = false;
            double lo1 = dr ? 40 : 150, hi1 = dr ? 230 : 600;
            if (me.sk1Cd == 0 && dist > lo1 && dist < hi1 && rnd.nextDouble() < 0.02) c.skill1 = true;
            else if (me.sk2Cd == 0 && dist > 100 && dist < (dr ? 420 : 700) && rnd.nextDouble() < 0.014) c.skill2 = true;
            else if (me.sk3Cd == 0 && dist > (dr ? 0 : 140) && rnd.nextDouble() < 0.01) c.skill3 = true;
        } else if (me.data.custom) {                       // Mamang Gufron: pakai 3 skill sesuai jarak
            c.skill1 = c.skill2 = false;
            if (me.sk1Cd == 0 && dist > 120 && dist < 520 && rnd.nextDouble() < 0.02) c.skill1 = true;
            else if (me.sk2Cd == 0 && dist > 150 && rnd.nextDouble() < 0.014) c.skill2 = true;
            else if (me.sk3Cd == 0 && dist > 170 && dist < 560 && rnd.nextDouble() < 0.014) c.skill3 = true;
        }
        if (rnd.nextDouble() < 0.003 && dist > 100) c.jump = true;
    }
}
