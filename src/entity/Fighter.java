package entity;

import controller.Controls;
import java.awt.geom.Rectangle2D;
import java.util.List;
import assets.Sfx;
import model.CharacterData;

/**
 * Satu petarung (pemain atau komputer): posisi, HP, state, serangan, dan fisika.
 * Class ini TIDAK menggambar apa pun; gambar ditangani assets.FighterRenderer,
 * sehingga stickman bisa diganti pixel art tanpa mengubah logika game.
 */
public class Fighter extends GameObject {

    public enum State { IDLE, WALK, JUMP, CROUCH, ATTACK, SKILL1, SKILL2, SKILL3, BLOCK, HIT, VICTORY, DEFEAT }

    public static final int ARENA_W = 960;
    public static final int GROUND_Y = 486;
    public static final double VK = 0.85;           // skala visual semua karakter (diperkecil)
    public static final double MAX_HP = 100;
    private static final double GRAVITY = 0.8;

    public final CharacterData data;
    // ATRIBUSI AI (Claude): strategi skill per karakter.
    private final SkillSet skills;
    public double vy;
    private double walkV;                          // kecepatan jalan halus (akselerasi)
    public boolean facingRight;
    public double hp = MAX_HP;
    public State state = State.IDLE;

    public int actionFrames, actionTotal;   // animasi serangan yang sedang berjalan
    public int hitStun;                     // frame tidak bisa bergerak setelah terkena
    public int atkCd, sk1Cd, sk2Cd, sk3Cd;  // cooldown berjalan
    public final int sk1CdMax, sk2CdMax, sk3CdMax;   // cooldown maksimum (skill 3 hanya karakter khusus)
    public int stateTime, djumpTime, fx;
    public int dashTime, dashCd, dashWindow, dashDir;   // dash (tekan Shift 2x)
    public boolean running;                              // lari (tahan Shift + arah)
    private boolean runWasDown, atkWasDown, comboQueued;
    public int comboStep;                                // kombo basic attack: 1 pukul, 2 pukulan, 3 pukul+tendang    // lama state, animasi lompat ganda, efek tabrakan
    private State lastState = State.IDLE;
    private boolean jumpWasDown, usedDouble;
    public int hitFlash, blockFlash;        // untuk efek visual
    public boolean actionHitDone;
    // catatan pukulan terakhir yang diterima (dipakai mode Bertahan untuk damage area skill)
    public int lastHitSeq, lastHitDir, lastHitStun;
    public double lastHitDmg, lastHitKnock;
    public boolean lastHitBlocked;
    private boolean skillHitCredited;                  // bonus energi: sekali per pemakaian skill

    /** Skill milik petarung ini mengenai musuh: +0,5 kotak energi, sekali per pemakaian skill (spam skill = bonus tiap pemakaian). */
    public void skillLanded() {
        if (skillHitCredited || !usesEnergy()) return;
        skillHitCredited = true;
        energy = Math.min(ENERGY_MAX, energy + 1.5);
    }
    public int juggleTime, pinTime, rushTime;     // dilempar ke udara, nyangkut di dinding, dash tabrak fase 3
    private double pinX, pinY;
    public static final int RUSH_CHARGE = 32, RUSH_TOTAL = 52;
    public int giantTime, giantIntro, giantEnd;   // DR T1RT4 mode raksasa (420 frame = 7 detik)
    public int stunFx;
    public double shield;                          // perisai (mode Bertahan): menyerap damage sebelum darah
    public int shieldFlash, energyRush;            // kilau perisai terkena; sisa frame energi dipercepat
    public Runnable onShieldBreak;                 // dipanggil saat perisai pecah
    public double energy = 4;                      // energi skill 0..9 (kotak biru di HUD)
    public int regenBoost;                         // memukul mempercepat pengisian energi
    public static final double ENERGY_MAX = 9;
    public double incomingMult = 1.0;              // pengali damage yang diterima (tingkat kesulitan AI)
    public int downFx;                             // efek "down" (garis di kepala)
    public int surpriseFx;                         // efek KAGET (tanda seru di kepala) saat kena CC tinggi
    public int slowTime, silhouette, cdBoost;      // slow (Megachan), siluet hitam, pengisian skill dipercepat (Mulyono)
    /** Mode Survival: semua musuh yang masih hidup (untuk skill area seperti Podium Rakyat). null/kosong = hanya lawan biasa. */
    public List<Fighter> allFoes;
    public List<Fighter> targets(Fighter opp) {
        return (allFoes == null || allFoes.isEmpty()) ? java.util.Collections.singletonList(opp) : allFoes;
    }
    public static final double HP_CAP = 160;       // batas darah saat heal melewati 100                             // sisa frame efek STUN (bintang berputar di kepala)
    private boolean airDashUsed, airDashing, kickWasDown;

    public Fighter(CharacterData data, double x, boolean facingRight) {
        super(x, GROUND_Y, 0);
        this.data = data;
        this.skills = SkillSets.of(data);
        this.facingRight = facingRight;
        // semakin tinggi Technique, semakin cepat cooldown skill
        double k = 1 - data.technique * 0.04;
        int[] cd = skills.cooldowns();
        this.sk1CdMax = (int) (cd[0] * k);
        this.sk2CdMax = (int) (cd[1] * k);
        this.sk3CdMax = (int) (cd[2] * k);
    }

    // ---------- atribut turunan ----------
    private double walkSpeed()     { return (2.6 + data.speed * 0.35) * (slowTime > 0 ? 0.45 : 1.0); }
    private double jumpPower()     { return 14 + data.speed * 0.3; }
    /** Basic attack karakter pemain 3x lebih sakit (tikus musuh tetap normal). */
    private double attackDamage()  { return (5 + data.power * 0.8) * (data.isRat() ? 1 : 1.5); }
    /** Menambah darah; boleh melewati 100 (maksimal HP_CAP). */
    public void heal(double amt)   { hp = Math.min(HP_CAP, hp + amt); }
    public boolean usesEnergy()     { return !data.isRat(); }
    public int skillCost(int n)     { return n == 3 ? 5 : 3; }

    /** Apakah skill n bisa dipakai (energi cukup; tikus musuh memakai cooldown biasa). */
    public boolean skillReady(int n) {
        if (!usesEnergy()) return (n == 1 ? sk1Cd : n == 2 ? sk2Cd : sk3Cd) == 0;
        return energy >= skillCost(n) - 1e-6;
    }

    private void spend(int n) {
        if (usesEnergy()) energy = Math.max(0, energy - skillCost(n));
    }

    /** Mengurangi darah pelan-pelan tanpa reaksi terpukul (efek slow/down Mulyono). */
    public void chip(double amt) {
        if (isDead() || state == State.DEFEAT || state == State.VICTORY) return;
        lose(amt * incomingMult);
        if (hp <= 0) {
            hp = 0;
            setDefeat();
        }
    }

    /** Mengurangi darah; perisai (jika ada) menyerap dulu. Perisai pecah -> onShieldBreak dipanggil. */
    private void lose(double d) {
        if (shield > 0 && d > 0) {
            double a = Math.min(shield, d);
            shield -= a;
            d -= a;
            shieldFlash = 8;
            if (shield <= 0.001) {
                shield = 0;
                if (onShieldBreak != null) onShieldBreak.run();
            }
        }
        hp -= d;
    }

    public boolean isGiant()       { return giantTime > 0; }
    /** DR T1RT4 saat skill 3 atau fase 3: kebal CC ringan dan serangan tidak memutus gerakannya. */
    boolean armored() {
        return skills.hasGiantForm() && (state == State.SKILL3 || giantTime > 0);
    }

    /** Melempar petarung ke udara: stun dan melayang sebentar. */
    void launch() {
        if (armored() || isDead() || state == State.DEFEAT || state == State.VICTORY) return;
        boolean flying = juggleTime > 0;               // sudah di udara: cukup perpanjang, jangan dilempar lagi
        stun(SkillTuning.TIRTA_AIR_TIME);
        juggleTime = SkillTuning.TIRTA_AIR_TIME;
        pinTime = 0;
        if (flying) return;
        vy = -20;
        vx *= 0.1;                                 // hampir lurus ke atas, supaya masih terjangkau
    }

    /** Mode Survival: musuh lain dalam area skill ikut terbang / nyangkut seperti musuh utama. */
    public void followAreaCC(Fighter primary) {
        if (primary.juggleTime >= SkillTuning.TIRTA_AIR_TIME - 1) {
            launch();
        } else if (primary.pinTime >= SkillTuning.TIRTA_WALL_TIME - 1
                && Math.abs(primary.pinX - x) <= SkillTuning.TIRTA_WALL_RANGE) {
            pin(primary.pinX);
        }
    }

    /** Mendorong petarung ke dinding dan menahannya di sana. */
    void pin(double wallX) {
        if (isDead() || state == State.DEFEAT || state == State.VICTORY) return;
        stun(SkillTuning.TIRTA_WALL_TIME, true);
        pinTime = SkillTuning.TIRTA_WALL_TIME;
        juggleTime = 0;
        pinX = wallX;
        pinY = Math.min(y, GROUND_Y - SkillTuning.TIRTA_PIN_H);   // yang sudah lebih tinggi tetap di tempatnya
    }

    /** Pengali ukuran saat mode raksasa (visual 3x, jangkauan serang menyesuaikan). */
    double sizeK()                 { return giantTime > 0 ? 2.4 : 1.0; }
    double reach()                 { return data.reach; }
    double skill1Damage()  { return 10 + data.technique; }
    double skill2Damage()  { return 13 + data.power * 1.2; }

    public boolean onGround() { return y >= GROUND_Y; }
    public boolean isDead()   { return hp <= 0; }

    // ATRIBUSI AI (Claude): implementasi GameObject.
    @Override
    public boolean isActive() {
        return !isDead();
    }

    @Override
    public Rectangle2D.Double bounds() {
        return hurtbox();
    }

    /** Kotak area yang bisa terkena serangan. */
    public Rectangle2D.Double hurtbox() {
        double h = (state == State.CROUCH) ? data.bodyH / 2 : data.bodyH;
        if (state == State.DEFEAT) h = 20;
        double k = sizeK();
        h *= k * 0.92;
        double w = data.bodyW * (giantTime > 0 ? 2.2 : 1.0) * 0.92;
        return new Rectangle2D.Double(x - w / 2, y - h, w, h);
    }

    // ---------- update per frame ----------
    public void update(Controls c, Fighter opp, List<Projectile> shots) {
        c.crouch = false;                                   // tidak ada jongkok
        if (usesEnergy() && state != State.DEFEAT && state != State.VICTORY) {
            double r = 0.0042 * (regenBoost > 0 ? 3 : 1) * (cdBoost > 0 ? 3 : 1) * (energyRush > 0 ? 4 : 1);   // pengisian lambat; memukul mempercepat
            energy = Math.min(ENERGY_MAX, energy + r);
        }
        if (regenBoost > 0) regenBoost--;
        if (energyRush > 0) energyRush--;
        if (shieldFlash > 0) shieldFlash--;
        if (downFx > 0) downFx--;
        if (surpriseFx > 0) surpriseFx--;
        if (atkCd > 0) atkCd--;
        if (sk1Cd > 0) sk1Cd--;
        if (sk2Cd > 0) sk2Cd--;
        if (hitFlash > 0) hitFlash--;
        if (blockFlash > 0) blockFlash--;
        if (state != lastState) {
            lastState = state;
            stateTime = 0;
        } else {
            stateTime++;
        }
        if (sk3Cd > 0) sk3Cd--;
        if (cdBoost > 0) {                                           // pengisian skill 3x lebih cepat
            cdBoost--;
            for (int i = 0; i < 2; i++) {
                if (sk1Cd > 0) sk1Cd--;
                if (sk2Cd > 0) sk2Cd--;
                if (sk3Cd > 0) sk3Cd--;
            }
        }
        if (slowTime > 0) slowTime--;
        if (silhouette > 0) silhouette--;
        if (djumpTime > 0) djumpTime--;
        if (stunFx > 0) stunFx--;
        if (armored()) slowTime = 0;
        if (giantIntro > 0) giantIntro--;
        if (giantEnd > 0) giantEnd--;
        if (giantTime > 0 && --giantTime == 0) giantEnd = 14;
        if (fx > 0) fx--;
        boolean jumpEdge = c.jump && !jumpWasDown;
        jumpWasDown = c.jump;
        boolean kickEdge = c.kick && !kickWasDown;
        kickWasDown = c.kick;
        boolean attackEdge = c.attack && !atkWasDown;
        atkWasDown = c.attack;
        if (data.hd && state == State.ATTACK && attackEdge && comboStep < 2 && actionFrames > 0) comboQueued = true;
        boolean runEdge = c.run && !runWasDown;
        runWasDown = c.run;
        running = false;
        if (dashTime > 0) dashTime--;
        if (dashCd > 0) dashCd--;
        if (dashWindow > 0) dashWindow--;

        if (state == State.DEFEAT || state == State.VICTORY) {
            giantTime = 0;
            juggleTime = pinTime = rushTime = 0;
            vx *= 0.85;
            physics();
            return;
        }
        if (hitStun > 0) {
            hitStun--;
            vx *= 0.9;
            physics();
            if (hitStun == 0) state = onGround() ? State.IDLE : State.JUMP;
            return;
        }
        if (rushTime > 0) {
            runRush(opp);
            physics();
            return;
        }
        if (actionFrames > 0) {
            runAction(opp, shots);
            physics();
            return;
        }

        if (onGround()) facingRight = opp.x >= x;

        if (onGround()) {
            usedDouble = false;
            airDashUsed = false;
            airDashing = false;
            if (runEdge && !c.block && !c.crouch) {              // Shift ditekan 2x cepat = DASH
                if (dashWindow > 0 && dashCd == 0 && (!usesEnergy() || energy >= 1)) {
                    if (usesEnergy()) energy -= 1;
                    dashWindow = 0;
                    Sfx.play("dash");
                    if (giantTime > 0 && skills.hasGiantForm()) {   // FASE 3: dash tabrak
                        rushTime = RUSH_TOTAL;
                        dashCd = 90;
                        walkV = vx = 0;
                        state = State.WALK;
                        physics();
                        return;
                    }
                    dashTime = 14;
                    dashCd = 42;
                    dashDir = (c.left && !c.right) ? -1 : (c.right && !c.left) ? 1 : (facingRight ? 1 : -1);
                } else {
                    dashWindow = 18;
                }
            }
            if (dashTime > 0) {
                vx = dashDir * 12.5 * (0.45 + 0.55 * dashTime / 14.0);
                walkV = 0;
                state = State.WALK;
                if (c.jump) {
                    vy = -jumpPower();
                    state = State.JUMP;
                }
            } else if (c.block) {
                state = State.BLOCK;
                vx = 0;
                walkV = 0;
            } else if (c.crouch) {
                state = State.CROUCH;
                vx = 0;
                walkV = 0;
            } else {
                vx = 0;
                running = c.run && (c.left != c.right) && (!usesEnergy() || energy > 0.03);   // tahan Shift + kiri/kanan = LARI
                if (running && usesEnergy()) energy = Math.max(0, energy - 0.013);       // lari menyedot energi
                double ws = walkSpeed() * (running ? 1.75 : 1.0);
                double target = 0;
                if (c.left) target -= ws;
                if (c.right) target += ws;
                if (c.axis != 0 && c.left != c.right) target = Math.max(-1, Math.min(1, c.axis)) * ws;   // analog
                if (model.Settings.smooth) {                         // gerakan halus: dipercepat / diperlambat bertahap
                    walkV += (target - walkV) * (target != 0 ? 0.28 : 0.32);
                    if (Math.abs(walkV) < 0.06) walkV = 0;
                    vx = walkV;
                } else {
                    walkV = target;
                    vx = target;
                }
                state = (Math.abs(vx) > 0.25) ? State.WALK : State.IDLE;
                if (c.jump) {
                    vy = -jumpPower();
                    state = State.JUMP;
                }
            }
        } else {
            state = State.JUMP;
            if (runEdge && !c.block) {                              // DASH DI UDARA: Shift 2x saat melompat
                if (dashWindow > 0 && dashCd == 0 && !airDashUsed && (!usesEnergy() || energy >= 1)) {
                    if (usesEnergy()) energy -= 1;
                    dashTime = 14;
                    dashCd = 42;
                    dashWindow = 0;
                    airDashUsed = true;
                    airDashing = true;
                    dashDir = (c.left && !c.right) ? -1 : (c.right && !c.left) ? 1 : (facingRight ? 1 : -1);
                    Sfx.play("dash");
                } else {
                    dashWindow = 18;
                }
            }
            if (dashTime > 0 && airDashing) {
                vx = dashDir * 12.5 * (0.45 + 0.55 * dashTime / 14.0);
                vy = -GRAVITY;                                       // melayang lurus selama dash
            } else if (airDashing) {
                airDashing = false;
                vx *= 0.4;
            }
            if ((data.custom || data.hd) && jumpEdge && !usedDouble) {       // lompat ganda (Mamang Gufron)
                usedDouble = true;
                vy = -jumpPower() * 0.95;
                djumpTime = 30;
            }
        }

        if (state != State.BLOCK) {
            boolean has3 = !data.skill3Name.isEmpty();
            if (has3 && c.skill3 && skillReady(3) && onGround() && giantTime == 0) {
                spend(3);
                sk3Cd = usesEnergy() ? 0 : sk3CdMax;
                begin(State.SKILL3, skills.duration(this, 3));
                Sfx.voice(this, skills.soundName(3));
            } else if (c.skill2 && !data.noSkills && skillReady(2) && onGround()) {
                spend(2);
                sk2Cd = usesEnergy() ? 0 : sk2CdMax;
                begin(State.SKILL2, skills.duration(this, 2));
                if (skills.hasVoice()) Sfx.voice(this, skills.soundName(2));
            } else if (c.skill1 && !data.noSkills && skillReady(1) && onGround()) {
                spend(1);
                sk1Cd = usesEnergy() ? 0 : sk1CdMax;
                begin(State.SKILL1, skills.duration(this, 1));
                if (skills.hasVoice()) Sfx.voice(this, skills.soundName(1));
            } else if (data.hd && kickEdge && atkCd == 0 && onGround()
                    && (!giantKick() || energy >= 1)) {             // X = TENDANGAN (fase 3: -1 energi)
                if (giantKick()) energy -= 1;
                atkCd = 44;
                regenBoost = 100;
                comboStep = 3;
                comboQueued = false;
                begin(State.ATTACK, giantKick() ? 42 : COMBO_DUR[3]);
                Sfx.play("swing");
            } else if ((data.hd ? attackEdge : c.attack) && atkCd == 0) {
                atkCd = data.hd ? 34 : 26;
                regenBoost = 100;
                comboStep = 1;
                comboQueued = false;
                begin(State.ATTACK, data.hd ? COMBO_DUR[1] : 18);
                Sfx.play("swing");
            }
        }
        physics();
    }

    // ---- kombo basic attack (karakter HD): klik 1x = 1 pukulan, 2x = 2 pukulan, 3x = 2 pukulan + tendangan ----
    private static final int[][] COMBO_HITS = {{}, {10}, {8, 20}, {24}};
    private static final int[] COMBO_DUR = {0, 22, 28, 34};

    private boolean giantKick() {
        return giantTime > 0 && skills.hasGiantForm();
    }

    /** Dash fase 3: ancang-ancang di tempat (Dash_0-3), lalu muncul di depan musuh (Dash_4) dan menabrak. */
    private void runRush(Fighter opp) {
        vx = 0;
        int e = RUSH_TOTAL - rushTime;
        rushTime--;
        if (e < RUSH_CHARGE) {
            facingRight = opp.x >= x;
        } else if (e == RUSH_CHARGE) {
            int dir = facingRight ? 1 : -1;
            x = Math.max(40, Math.min(ARENA_W - 40, opp.x - dir * 80));
            if (opp.takeHit(SkillTuning.TIRTA_DASH_DMG, dir, 9, SkillTuning.TIRTA_DASH_STUN)) {
                opp.stun(SkillTuning.TIRTA_DASH_STUN);
                skillLanded();
            }
        }
        if (rushTime == 0) state = State.IDLE;
    }

    private void comboAttack(Fighter opp, int elapsed) {
        int step = comboStep;
        int[] hits = step == 3 && giantKick() ? new int[]{20} : COMBO_HITS[step];
        int dirC = facingRight ? 1 : -1;
        if (elapsed < 5) vx = dirC * 3.2;                // maju sedikit tiap serangan supaya kombo nyambung
        else vx *= 0.75;
        for (int k = 0; k < hits.length; k++) {
            if (elapsed != hits[k]) continue;
            boolean kick = step == 3;
            double mult = step == 1 ? 0.85 : step == 2 ? 0.55 : 1.25;
            if (giantKick()) mult *= SkillTuning.TIRTA_BASIC_DMG / 1.25;   // 1.25 = bonus raksasa di tryHit
            if (kick) {
                boolean low = opp.onGround();
                if (tryHit(opp, data.reach + 16, attackDamage() * mult, -84, -18, 13, 26) && giantKick() && low) opp.launch();
            } else if (giantKick() && opp.onGround()) {
                // fase 3: pukulan tidak mengenai musuh yang di tanah, tendang dulu (X) atau pakai skill 1
            } else tryHit(opp, data.reach, attackDamage() * mult, giantKick() ? -130 : -92, -50, step == 1 ? 3 : 2.2, step == 1 ? 14 : 13);
            if (k > 0 || step > 1) Sfx.play("swing");
        }
        if (actionFrames == 0 && comboQueued && step < 2) {          // sambung ke serangan berikutnya
            comboStep++;
            comboQueued = false;
            begin(State.ATTACK, COMBO_DUR[comboStep]);
            Sfx.play("swing");
        }
    }

    private void begin(State s, int frames) {
        state = s;
        if (s == State.SKILL1 || s == State.SKILL2 || s == State.SKILL3) skillHitCredited = false;   // skill baru = bonus baru
        dashTime = 0;
        actionFrames = frames;
        actionTotal = frames;
        actionHitDone = false;
        if (onGround()) vx = 0;
    }

    private void runAction(Fighter opp, List<Projectile> shots) {
        int dir = facingRight ? 1 : -1;
        int elapsed = actionTotal - actionFrames;
        actionFrames--;
        switch (state) {
            case ATTACK:
                if (data.hd) comboAttack(opp, elapsed);
                else if (elapsed == 6) tryHit(opp, data.reach, attackDamage(), -92, -50, 5, 14);
                break;
            case SKILL1:
                skills.skill1(this, opp, shots, elapsed, dir);
                break;
            case SKILL2:
                skills.skill2(this, opp, shots, elapsed, dir);
                break;
            case SKILL3:
                skills.skill3(this, opp, shots, elapsed, dir);
                break;
            default:
                break;
        }
        if (actionFrames == 0) state = onGround() ? State.IDLE : State.JUMP;
    }

    /** Cek apakah kotak serangan mengenai lawan. Jika ya, lawan menerima damage. */
    boolean tryHit(Fighter opp, double reach, double dmg, double top, double bottom,
                           double knock, int stun) {
        int dir = facingRight ? 1 : -1;
        if (giantTime > 0) {                      // mode raksasa: jangkauan 2.4x, damage 1.25x
            double k = sizeK();
            reach *= k;
            top *= k;
            bottom *= k;
            dmg *= 1.25;
        }
        double x1 = Math.min(x, x + dir * reach);
        double x2 = Math.max(x, x + dir * reach);
        Rectangle2D.Double box = new Rectangle2D.Double(x1, y + top, x2 - x1, bottom - top);
        if (!logic.Collision.overlaps(box, opp.hurtbox())) return false;
        opp.takeHit(dmg, dir, knock, stun);
        if (usesEnergy()) energy = Math.min(ENERGY_MAX, energy + 0.2);      // pukulan kena -> energi terisi
        return true;
    }

    /** dir = arah serangan (+1 dari kiri ke kanan, -1 sebaliknya). */
    public boolean takeHit(double dmg, int dir, double knock, int stun) {
        if (state == State.DEFEAT || state == State.VICTORY) return false;
        if (dashTime > 8) return false;                 // dash: kebal sesaat (menghindar)
        boolean hurt = true;
        lastHitSeq++;
        lastHitDmg = dmg;
        lastHitDir = dir;
        lastHitKnock = knock;
        lastHitStun = stun;
        lastHitBlocked = false;
        dmg *= incomingMult;
        if (armored()) {                                // skill 3 / fase 3: damage kecil, hanya CC kuat yang tembus
            dmg *= SkillTuning.TIRTA_ARMOR_DMG;
            if (stun < SkillTuning.TIRTA_STRONG_CC) {
                lose(dmg * (1 - data.defense * 0.04) / data.hpMult);
                hitFlash = 8;
                Sfx.play("hit");
                if (hp <= 0) {
                    hp = 0;
                    setDefeat();
                }
                return false;
            }
        }
        boolean facingAttacker = (dir > 0 && !facingRight) || (dir < 0 && facingRight);
        if (state == State.BLOCK && facingAttacker) {
            lose(dmg * 0.15 / data.hpMult);   // block: damage hanya sedikit
            vx = dir * knock * 0.3;
            blockFlash = 8;
            lastHitBlocked = true;
            hurt = false;
            Sfx.play("block");
        } else {
            lose(dmg * (1 - data.defense * 0.04) / data.hpMult);   // semakin tinggi Defense, semakin kecil damage
            hitStun = Math.max((int) Math.round(stun * data.stunMult), Math.max(juggleTime, pinTime));
            if (state == State.SKILL1 || state == State.SKILL2 || state == State.SKILL3) Sfx.stopVoice(this);   // skill dibatalkan -> suara berhenti
            state = State.HIT;
            actionFrames = 0;
            rushTime = 0;
            vx = juggleTime > 0 ? dir * knock * 0.12 : dir * knock;   // di udara: tetap dalam jangkauan
            if (stun > 20 && onGround()) vy = -6;
            hitFlash = 8;
            comboQueued = false;
            Sfx.play("hit");
        }
        if (hp <= 0) {
            hp = 0;
            setDefeat();
            vx = dir * knock;
        }
        return hurt;
    }

    /** Block pecah oleh skill: sisa damage yang tadi diredam masuk, lalu terkena stun. */
    public void guardBreak(double rawDmg, int dir) {
        if (isDead() || state == State.DEFEAT || state == State.VICTORY) return;
        lose(rawDmg * incomingMult * 0.85 * (1 - data.defense * 0.04) / data.hpMult);
        blockFlash = 0;
        hitFlash = 10;
        vx = dir * 4;
        Sfx.play("hit");
        if (hp <= 0) {
            hp = 0;
            setDefeat();
        } else {
            stun(80);
        }
    }

    /** Membuat lawan pingsan (STUN) beberapa frame + efek bintang. Tidak mempan pada mode raksasa. */
    public void stun(int frames) {
        stun(frames, false);
    }

    /** strong = CC kuat (kaget, dinding): tembus kekebalan DR T1RT4. */
    void stun(int frames, boolean strong) {
        if (isDead() || state == State.DEFEAT || state == State.VICTORY) return;
        if (armored() && !strong && frames < SkillTuning.TIRTA_STRONG_CC) return;
        rushTime = 0;
        hitStun = Math.max(hitStun, frames);
        state = State.HIT;
        actionFrames = 0;
        stunFx = hitStun;
    }

    public void setVictory() {
        if (state == State.DEFEAT) return;
        state = State.VICTORY;
        actionFrames = 0;
        hitStun = 0;
        vx = 0;
    }

    public void setDefeat() {
        state = State.DEFEAT;
        actionFrames = 0;
        hitStun = 0;
    }

    private void physics() {
        x += vx;
        y += vy;
        if (juggleTime > 0) {
            juggleTime--;
            if (y <= GROUND_Y - SkillTuning.TIRTA_AIR_H && vy <= 1) {   // melayang di puncak
                y = GROUND_Y - SkillTuning.TIRTA_AIR_H;
                vy = 0;
                x = Math.max(40, Math.min(ARENA_W - 40, x));
                return;
            }
        }
        if (pinTime > 0) {                                     // terdorong lalu nyangkut di dinding
            pinTime--;
            x += Math.max(-24, Math.min(24, pinX - x));
            y += Math.max(-14, Math.min(14, pinY - y));
            vx = vy = 0;
            return;
        }
        if (y < GROUND_Y) {
            vy += GRAVITY;
        } else {
            y = GROUND_Y;
            vy = 0;
        }
        x = Math.max(40, Math.min(ARENA_W - 40, x));
    }
}
