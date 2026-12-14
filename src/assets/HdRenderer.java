package assets;

import entity.Fighter;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.RadialGradientPaint;

/**
 * Renderer karakter sprite-sheet HD (MULYONO, MEGACHAN, FUF4F4, DR T1RT4).
 * Animasi: idle, walk, run, jump, double jump, attack1/2/3 (kombo), block, crouch, dash.
 * Dua gaya sheet didukung otomatis:
 *   - "absolut"  (walkr/walkl/runr/runl/dashr)    : sheet dipilih dari arah gerak (Mulyono)
 *   - "relatif"  (walk/run/dashf/dashb, hadap kanan): dibalik sesuai arah hadap; mundur = animasi dibalik
 */
public class HdRenderer {
    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public static void draw(Graphics2D g, Fighter f, long tick) {
        String id = f.data.id();
        HdSprites.Atlas A = HdSprites.get(id);
        double x = f.x, y = f.y;
        boolean flip = !f.facingRight;
        int dirF = f.facingRight ? 1 : -1;
        int e = f.actionTotal - f.actionFrames;
        boolean abs = A.has("walkr_0");

        boolean giant = f.giantTime > 0;
        double sw = (52 - Math.min(28, (Fighter.GROUND_Y - f.y) * 0.16)) * (giant ? 2.6 : 1.0);
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(new Ellipse2D.Double(f.x - sw / 2, Fighter.GROUND_Y - 5, sw, 11));

        if (giant && A.has("g_idle_0")) {
            drawGiant(g, f, A, id, tick, e, flip);
            return;
        }

        String n = "idle_0";
        double sx = 1, sy = 1, rot = 0, dx = 0, dy = 0;
        boolean fl = flip;

        if (f.dashTime > 0 && f.state != Fighter.State.ATTACK) {           // ---- DASH
            int cnt = abs ? A.count("dashr") : A.count("dashf");
            int idx = clamp((14 - f.dashTime) * cnt / 14, 0, cnt - 1);
            if (abs) {
                n = "dashr_" + idx;
                fl = f.dashDir < 0;
            } else {
                boolean forward = (f.dashDir > 0) == f.facingRight;
                n = (forward ? "dashf_" : "dashb_") + idx;
            }
            HdSprites.draw(g, id, n, x, y, fl, 1, 1, 0, 1f);
            return;
        }

        switch (f.state) {
            case IDLE: {
                int cnt = A.count("idle");
                if (cnt > 1) {
                    n = "idle_" + (tick / 7 % cnt);
                } else {                                                   // napas buatan
                    n = "idle_0";
                    double b = Math.sin(tick * 0.09);
                    sy = 1 + 0.012 * b;
                    sx = 1 - 0.005 * b;
                }
                break;
            }
            case WALK: {
                if (abs) {
                    boolean right = f.vx >= 0;
                    fl = false;
                    if (f.running) {
                        int cnt = Math.max(1, A.count("runr") - 1);
                        n = (right ? "runr_" : "runl_") + (tick / 3 % cnt);
                    } else {
                        int cnt = A.count("walkr");
                        n = (right ? "walkr_" : "walkl_") + (tick / 5 % cnt);
                    }
                } else {
                    boolean forward = (f.vx >= 0) == f.facingRight;
                    String an = f.running ? "run" : "walk";
                    int cnt = A.count(an);
                    int step = (int) (tick / (f.running ? 3 : 5) % cnt);
                    n = an + "_" + (forward ? step : cnt - 1 - step);      // mundur = animasi dibalik
                }
                break;
            }
            case JUMP: {
                int dc = A.count("djump");
                if (f.djumpTime > 0 && dc > 3) {
                    int idx = clamp(1 + (30 - f.djumpTime) * (dc - 3) / 30, 1, dc - 2);
                    n = "djump_" + idx;
                } else {
                    int cnt = A.count("jump");
                    int hi = cnt >= 8 ? cnt - 3 : cnt - 2;
                    double t = Math.max(0, Math.min(1, (f.vy + 14) / 28.0));
                    n = "jump_" + clamp(1 + (int) Math.round(t * (hi - 1)), 1, hi);
                }
                break;
            }
            case CROUCH: {
                if (abs) {
                    n = "crouch_" + (f.stateTime < 4 ? 1 : 2);
                } else {
                    n = "crouch_" + (f.stateTime < 3 ? 1 : f.stateTime < 6 ? 2 : 3);
                }
                break;
            }
            case ATTACK: {
                int step = Math.max(1, Math.min(3, f.comboStep));
                String an = "attack" + step;
                if (!A.has(an + "_0")) an = "attack1";
                int cnt = A.count(an);
                n = an + "_" + clamp(e * cnt / Math.max(1, f.actionTotal), 0, cnt - 1);
                break;
            }
            case SKILL1:
            case SKILL2:
            case SKILL3: {
                int sk = f.state == Fighter.State.SKILL1 ? 1 : f.state == Fighter.State.SKILL2 ? 2 : 3;
                String an = "s" + sk;
                int cnt = A.count(an);
                if (cnt > 0) n = an + "_" + skillIdx(id, sk, e, f.actionTotal, cnt);
                dy += hover(id, sk, e);
                break;
            }
            case BLOCK: {
                int enter = 1, hold = abs ? 3 : 2, flash = abs ? 2 : 3;
                n = "block_" + (f.blockFlash > 0 ? flash : (f.stateTime < 4 && f.stateTime > 0 ? enter : hold));
                break;
            }
            case HIT:
                n = abs ? "jump_6" : "crouch_2";                           // belum ada sheet "kena hit"
                dx = (tick % 4 < 2 ? 3 : -3) * (f.hitFlash > 0 ? 1 : 0);
                break;
            case VICTORY: {
                int dc = A.count("djump");
                n = abs ? "djump_5" : "djump_" + clamp(3, 0, dc - 1);      // belum ada sheet "menang"
                dy = -Math.abs(Math.sin(tick * 0.11)) * 12;
                break;
            }
            case DEFEAT: {
                int kc = A.count("ko");
                if (kc > 0) {                                              // sprite Knockout khusus (jatuh ke tanah)
                    n = "ko_" + Math.min(kc - 1, f.stateTime / 5);
                    break;
                }
                n = abs ? "crouch_2" : "crouch_3";                       // tanpa sheet KO: jatuh ke belakang + memantul
                double p = Math.min(1.0, f.stateTime / 24.0);
                p = 1 - (1 - p) * (1 - p);
                rot = -dirF * p * Math.PI / 2 * 0.97;
                dy = 12 * p;
                if (f.stateTime > 24 && f.stateTime < 50) dy -= Math.abs(Math.sin((f.stateTime - 24) * 0.19)) * 12 * (1 - (f.stateTime - 24) / 26.0);
                break;
            }
            default:
                break;
        }
        if (id.equals("megachan") && f.state == Fighter.State.SKILL2) {
            sx *= entity.SkillTuning.MEGA_SK2_SCALE;
            sy *= entity.SkillTuning.MEGA_SK2_SCALE;
        }
        if (!A.has(n)) n = "idle_0";
        HdSprites.draw(g, id, n, x + dx, y + dy, fl, sx, sy, rot, 1f);
    }

    // ---- jadwal animasi skill (batas akhir tiap frame, dalam frame game) ----
    private static final int[] KD1 = {5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 96};
    private static final int[] KD2 = {6, 12, 18, 26, 36, 46, 56, 66, 76, 82, 88, 94, 98, 102, 106, 110};
    private static final int[] KD3 = {8, 16, 24, 40, 50, 60, 70, 80, 90, 100, 110, 118, 126, 134, 142, 150};

    private static final int[] MUL1 = {10, 20, 28, 36, 48, 80, 112, 124, 134, 150};
    private static final int[] MUL2 = {9, 18, 29, 41, 53, 66, 79, 92, 108, 131, 150};

    /** Ketinggian melayang (negatif = naik) untuk skill terbang Mulyono (skill 1) & Megachan (skill 2). */
    private static double hover(String id, int sk, int e) {
        double h = 0;
        if (id.equals("mulyono") && sk == 1) h = e < 28 ? 0 : e < 56 ? (e - 28) / 28.0 : e < 112 ? 1 : e < 134 ? (134 - e) / 22.0 : 0;
        if (id.equals("megachan") && sk == 2) h = e < 12 ? 0 : e < 30 ? (e - 12) / 18.0 : e < 100 ? 1 : e < 116 ? (116 - e) / 16.0 : 0;
        if (h <= 0) return 0;
        h = h * h * (3 - 2 * h);
        return -(id.equals("mulyono") ? 105 : 70) * h;
    }

    private static int skillIdx(String id, int sk, int e, int total, int cnt) {
        if (id.equals("mulyono") && sk == 3) {                        // frame 4-9 diulang selama suara pidato
            if (e < 10) return 0;
            if (e < 24) return 1;
            if (e < 40) return 2;
            if (e < 1010) return 3 + ((e - 40) / 8) % 6;
            if (e < 1040) return 9;
            if (e < 1060) return 10;
            return Math.min(11, cnt - 1);
        }
        if (id.equals("megachan")) {
            if (sk == 1) return Math.min(cnt - 1, e < 10 ? 0 : e < 20 ? 1 : e < 30 ? 2 : e < 40 ? 3 : e < 150 ? 4 + ((e - 40) / 10) % 3 : 7);
            if (sk == 2) return Math.min(cnt - 1, e < 12 ? 0 : e < 100 ? 1 + (e / 8) % 3 : 6);
            if (sk == 3) return Math.min(cnt - 1, e < 10 ? 0 : e < 20 ? 1 : e < 30 ? 2 : e < 110 ? 3 + ((e - 30) / 6) % 4 : 7);
        }
        int[] tbl = null;
        if (id.equals("mulyono")) tbl = sk == 1 ? MUL1 : MUL2;
        if (id.equals("kang_dm")) tbl = sk == 1 ? KD1 : sk == 2 ? KD2 : KD3;
        if (tbl != null) {
            for (int i = 0; i < tbl.length && i < cnt; i++) if (e < tbl[i]) return i;
            return Math.min(tbl.length, cnt) - 1;
        }
        return clamp(e * cnt / Math.max(1, total), 0, cnt - 1);
    }

    /** DR T1RT4 dalam mode raksasa (sprite g_*). */
    private static void drawGiant(Graphics2D g, Fighter f, HdSprites.Atlas A, String id, long tick, int e, boolean flip) {
        double k = f.giantIntro > 0 ? 0.45 + 0.55 * (1 - f.giantIntro / 16.0) : 1.0;
        // aura merah berdenyut
        double pr = 150 + 12 * Math.sin(tick * 0.2);
        g.setPaint(new RadialGradientPaint((float) f.x, (float) (f.y - 150), (float) pr, new float[]{0f, 1f},
                new Color[]{new Color(255, 70, 30, 55), new Color(255, 70, 30, 0)}));
        g.fill(new Ellipse2D.Double(f.x - pr, f.y - 150 - pr, pr * 2, pr * 2));
        String n = "g_idle_0";
        double dx = 0;
        boolean fl = flip;
        int dirF = f.facingRight ? 1 : -1;
        if (f.rushTime > 0) {                                        // dash tabrak: Dash_0-3 di tempat, Dash_4 menerjang
            int re = Fighter.RUSH_TOTAL - f.rushTime;
            boolean lunge = re > Fighter.RUSH_CHARGE;
            n = "g_dash_" + (lunge ? 4 : Math.min(3, re / 8));
            g.setColor(new Color(255, 220, 150, 170));
            for (int i = 0; i < 6; i++) {                            // garis kecepatan di belakang
                int ly = (int) f.y - 40 - i * 38;
                int lx = (int) (f.x - dirF * (90 + (tick * 17 + i * 31) % 60));
                g.fillRect(Math.min(lx, lx - dirF * 70), ly, 70, 3);
            }
            if (lunge) {
                for (int i = 3; i >= 1; i--) HdSprites.draw(g, id, n, f.x - dirF * i * 55, f.y, fl, k, k, 0, 0.18f);
            }
        } else if (f.dashTime > 0 && f.state != Fighter.State.ATTACK) {
            int cnt = A.count("g_run");
            n = "g_run_" + (tick / 2 % Math.max(1, cnt));
            fl = f.dashDir < 0;
        } else {
            switch (f.state) {
                case IDLE: n = "g_idle_" + (tick / 7 % Math.max(1, A.count("g_idle"))); break;
                case WALK: {
                    boolean forward = (f.vx >= 0) == f.facingRight;
                    String an = f.running ? "g_run" : "g_walk";
                    int cnt = Math.max(1, A.count(an));
                    int step = (int) (tick / (f.running ? 3 : 5) % cnt);
                    n = an + "_" + (forward ? step : cnt - 1 - step);
                    break;
                }
                case JUMP: {
                    if (f.djumpTime > 0 && A.count("g_djump") > 3) {
                        n = "g_djump_" + clamp((30 - f.djumpTime) * 4 / 30, 0, 3);
                    } else {
                        int cnt = A.count("g_jump");
                        int hi = Math.max(1, cnt - 3);
                        double t = Math.max(0, Math.min(1, (f.vy + 14) / 28.0));
                        n = "g_jump_" + clamp(1 + (int) Math.round(t * (hi - 1)), 1, hi);
                    }
                    break;
                }
                case CROUCH: n = "g_jump_0"; break;
                case ATTACK: {
                    int step = Math.max(1, Math.min(3, f.comboStep));
                    String an = "g_attack" + step;
                    int cnt = Math.max(1, A.count(an));
                    n = an + "_" + clamp(e * cnt / Math.max(1, f.actionTotal), 0, cnt - 1);
                    break;
                }
                case SKILL1: {
                    int cnt = Math.max(1, A.count("g_s1"));
                    n = "g_s1_" + clamp(e * cnt / Math.max(1, f.actionTotal), 0, cnt - 1);
                    break;
                }
                case SKILL2: {
                    int cnt = Math.max(1, A.count("g_s2"));
                    n = "g_s2_" + clamp(e / 7, 0, cnt - 1);           // frame terakhir ditahan selama laser
                    break;
                }
                case HIT:
                    dx = (tick % 4 < 2 ? 4 : -4) * (f.hitFlash > 0 ? 1 : 0);
                    break;
                case BLOCK:
                    break;
                default:
                    break;
            }
        }
        if (!A.has(n)) n = "g_idle_0";
        HdSprites.draw(g, id, n, f.x + dx, f.y, fl, k, k, 0, 1f);
    }
}
