package assets;

import entity.Fighter;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;

/** Menggambar Mamang Gufron dari sprite sheet (idle, jalan, lari, dash, lompat, blok, 3 skill, dll). */
public class GufronRenderer {

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public static void draw(Graphics2D g, Fighter f, long tick) {
        double x = f.x, y = f.y;
        boolean flip = !f.facingRight;
        int dir = f.facingRight ? 1 : -1;
        int e = f.actionTotal - f.actionFrames;          // detik animasi aksi (tick)

        double sw = 50 - Math.min(26, (Fighter.GROUND_Y - f.y) * 0.15);
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(new Ellipse2D.Double(f.x - sw / 2, Fighter.GROUND_Y - 5, sw, 10));

        String n = "idle_0";
        double dy = 0;
        float alpha = 1f;
        switch (f.state) {
            case IDLE:
                n = "idle_" + (tick / 7 % 6);
                break;
            case WALK:
                if (f.dashTime > 0) {                                   // dash: 12 frame
                    n = "dash_" + clamp((14 - f.dashTime) * 12 / 14, 0, 11);
                    flip = f.vx < 0;
                } else if (f.running) {                                 // lari
                    n = "run_" + (tick / 3 % 6);
                    flip = f.vx < 0;
                } else if ((f.vx > 0) == f.facingRight) {
                    n = "walkf_" + (tick / 5 % 5);
                } else {
                    n = "walkb_" + (tick / 5 % 6);
                }
                break;
            case JUMP:
                if (f.djumpTime > 0) {
                    n = "djump_" + clamp((30 - f.djumpTime) * 7 / 30, 0, 6);
                } else {
                    n = "jump_" + clamp((int) ((f.vy + 14) / 28 * 6), 0, 5);
                }
                break;
            case CROUCH:
                n = "jump_5";
                break;
            case ATTACK:
                n = "attack_" + clamp(e * 6 / 18, 0, 5);
                break;
            case BLOCK:
                if (f.blockFlash > 0) n = f.blockFlash > 4 ? "block_4" : "block_5";
                else if (f.stateTime < 4 && f.stateTime > 0) n = "block_1";
                else if (f.stateTime < 8 && f.stateTime > 0) n = "block_2";
                else n = "block_3";
                break;
            case HIT:
                n = f.stateTime < 6 ? "fall_0" : "fall_1";
                break;
            case VICTORY:
                n = "startup_4";
                break;
            case DEFEAT:
                n = "death_" + clamp(f.stateTime / 7, 0, 5);
                break;
            case SKILL1:
                n = "s1_" + clamp(e * 20 / 50, 0, 19);
                break;
            case SKILL2:
                n = skill2Frame(e);
                break;
            case SKILL3:
                drawSkill3(g, f, e, dir, flip);
                return;
            default:
                break;
        }
        GufronSprites.draw(g, n, x, y + dy, flip, 1.0, alpha);
    }

    /** Skill 2: angkat tongkat berapi -> ayun & bidik -> laser. Laser menyala di e = 68. */
    private static String skill2Frame(int e) {
        if (e < 30) return "s2_" + clamp(e / 5, 0, 5);
        if (e < 60) return "s2_" + (6 + clamp((e - 30) / 5, 0, 5));
        if (e < 64) return "s2_12";
        if (e < 68) return "s2_13";
        if (e < 92) return "s2_15";
        if (e < 100) return "s2_14";
        return "s2_12";
    }

    /** Skill 3: kumpul tenaga (7 frame) -> ledakan cahaya + asap (frame ke-4 = babi muncul) -> asap memudar. */
    private static void drawSkill3(Graphics2D g, Fighter f, int e, int dir, boolean flip) {
        double x = f.x, y = f.y;
        if (e < 35) {
            GufronSprites.draw(g, "s3_" + clamp(e / 5, 0, 6), x, y, flip);
        } else if (e < 56) {
            GufronSprites.draw(g, "s3_" + (7 + clamp((e - 35) / 7, 0, 2)), x, y, flip);
        } else if (e < 66) {
            GufronSprites.draw(g, "s3_10", x, y, flip);                  // asap tebal, babi hutan muncul
        } else {
            GufronSprites.draw(g, "s3_10b", x, y, flip);
            float a = Math.max(0f, 1f - (e - 66) / 30f);                  // asap memudar
            if (a > 0f) {
                int off = GufronSprites.extra("s3_smoke_off", 212);
                GufronSprites.draw(g, "s3_smoke", x + dir * off - dir * 0, y, flip, 1.0, a);
            }
        }
    }
}
