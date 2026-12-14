package game;

import assets.Backdrop;
import assets.FighterRenderer;
import assets.Sfx;
import controller.Controls;
import controller.InputHandler;
import controller.PlayerController;
import entity.AIController;
import entity.Fighter;
import entity.Projectile;
import exception.SaveException;
import logic.SurvivalSave;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import main.Main;
import controller.ScoreController;
import exception.DatabaseException;
import logic.ScoreCalculator;
import model.Account;
import util.AppLog;
import model.CharacterData;
import ui.ScreenPanel;
import ui.UI;

/**
 * Mode "Ikut Pertarungan" (Bertahan): musuh datang terus tiap babak sampai darah pemain habis.
 * Selesai satu babak -> pilih 1 dari 3 peningkatan (Damage / Darah / Pertahanan).
 * Skor disimpan ke database untuk papan skor.
 */
// ATRIBUSI AI (Claude): pemanggilan database diganti lewat controller + penanganan GameException dibuat dengan bantuan AI
//   (syarat 4 dan 7); tampilan/logika lain tidak diubah.
public class SurvivalPanel extends ScreenPanel {
    private final ScoreController scoreCtrl = new ScoreController();

    private enum Phase { INTRO, FIGHT, UPGRADE, DEAD }

    private static final double DMG_STEP = 0.25;          // +25% damage per pilihan
    private static final double HP_STEP = 50;             // +50 darah maksimum per pilihan
    private static final double REGEN_PCT = 0.02;         // 2% darah maks per detik (tanpa terkena damage)
    private static final double SHIELD_STEP = 50;         // +50 perisai per pilihan
    private static final int REGEN_DELAY = 180;           // 3 detik tidak terkena damage
    private static final int RUSH_FRAMES = 300;           // energi dipercepat 5 detik
    private static final double HEAL_BETWEEN = 0.15;      // pulih 15% darah maks tiap babak selesai

    /** Satu musuh di arena. */
    private static final class Foe {
        final Fighter f;
        final AIController ai = new AIController();
        final Controls c = new Controls();
        final int level, points;
        int dead;
        boolean counted;

        Foe(Fighter f, int level, int points) {
            this.f = f;
            this.level = level;
            this.points = points;
        }
    }

    private final InputHandler in;
    private final PlayerController pc1;
    private final Controls c1 = new Controls();
    private final Random rnd = new Random();
    private final List<Projectile> shots = new ArrayList<>();
    private final java.util.Map<Projectile, Boolean> ultShots = new java.util.IdentityHashMap<>();   // bola/efek dari skill pamungkas
    private final List<Foe> foes = new ArrayList<>();
    private final Fighter dummy = new Fighter(CharacterData.rat("-", 1, 0, 1, 3, 1, 1, 0), -2000, false);

    private CharacterData hero;
    private Fighter p1;
    private Backdrop.Bg bg;
    private BufferedImage fallbackBg;
    private Phase phase = Phase.INTRO;
    private boolean paused, saved, saveOk;

    // statistik pemain
    private double maxHp, dmgMult, shieldMax, trail;
    private int dmgPicks, hpPicks, shieldPicks;
    private int round, kills, points, totalFrames, sinceHit, phaseTimer, clearTimer;
    private double lastHp, lastShield;
    // ATRIBUSI AI (Claude): keadaan awal babak, dipakai fitur simpan supaya babak tidak bisa diulang untuk menambah skor.
    private int startKills, startPoints, startFrames;
    private double startHp;
    private String saveError = "";
    // babak
    private int quota, spawned, spawnTimer, maxAlive, ringFx;
    private int selCard = 0;
    private final Rectangle[] cards = {new Rectangle(60, 170, 260, 270), new Rectangle(350, 170, 260, 270), new Rectangle(640, 170, 260, 270)};

    public SurvivalPanel(InputHandler in) {
        this.in = in;
        pc1 = PlayerController.player1(in);
        backAction = () -> paused = true;
        backX = 10;
        backY = 498;
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                if (phase != Phase.UPGRADE) return;
                Point2D.Double p = toLogical(e.getPoint());
                for (int i = 0; i < 3; i++) if (cards[i].contains(p)) selCard = i;
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (phase != Phase.UPGRADE) return;
                Point2D.Double p = toLogical(e.getPoint());
                for (int i = 0; i < 3; i++) if (cards[i].contains(p)) {
                    selCard = i;
                    pick(i);
                }
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    // ------------------------------------------------------------------ mulai
    public void start(CharacterData h) {
        hero = h;
        bg = Backdrop.load(Backdrop.PRACTICE);
        if (bg == null) {
            java.util.List<Backdrop.Info> l = Backdrop.maps();
            if (!l.isEmpty()) bg = Backdrop.load(l.get(rnd.nextInt(l.size())).id);
        }
        fallbackBg = makeFallback();
        maxHp = Fighter.MAX_HP;
        dmgMult = 1;
        shieldMax = 0;
        dmgPicks = hpPicks = shieldPicks = 0;
        round = 1;
        kills = points = totalFrames = 0;
        saved = saveOk = paused = false;
        p1 = new Fighter(hero, 480, true);
        p1.onShieldBreak = this::shieldBroken;
        lastHp = p1.hp;
        trail = p1.hp;
        beginRound();
    }

    // ATRIBUSI AI (Claude): simpan dan lanjutkan dibuat dengan bantuan AI.
    /** Melanjutkan permainan dari simpanan (mengulang dari awal babak yang tersimpan). */
    public void resume(CharacterData h, SurvivalSave s) {
        start(h);
        round = s.round;
        kills = s.kills;
        points = s.points;
        totalFrames = s.frames;
        dmgPicks = s.damagePicks;
        hpPicks = s.healthPicks;
        shieldPicks = s.shieldPicks;
        dmgMult = 1 + DMG_STEP * dmgPicks;
        maxHp = Fighter.MAX_HP + HP_STEP * hpPicks;
        shieldMax = SHIELD_STEP * shieldPicks;
        p1.hp = Math.min(maxHp, s.hp);
        lastHp = trail = p1.hp;
        beginRound();
        if (s.choosingUpgrade) {
            selCard = 0;
            phase = Phase.UPGRADE;
        }
    }

    private void saveAndQuit() {
        if (!Account.isLoggedIn()) return;
        boolean between = phase == Phase.UPGRADE;
        SurvivalSave s = new SurvivalSave();
        s.hero = hero.id();
        s.round = round;
        s.kills = between ? kills : startKills;
        s.points = between ? points : startPoints;
        s.frames = between ? totalFrames : startFrames;
        s.hp = between ? p1.hp : startHp;
        s.damagePicks = dmgPicks;
        s.healthPicks = hpPicks;
        s.shieldPicks = shieldPicks;
        s.choosingUpgrade = between;
        try {
            s.write(SurvivalSave.fileFor(Account.currentName()));
            leave();
        } catch (SaveException e) {
            AppLog.warn("Permainan tidak tersimpan", e);
            saveError = e.getMessage();
        }
    }

    private BufferedImage makeFallback() {
        BufferedImage im = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = im.createGraphics();
        g.setPaint(new GradientPaint(0, 0, new Color(40, 60, 110), 0, H, new Color(20, 24, 50)));
        g.fillRect(0, 0, W, H);
        g.setColor(new Color(30, 30, 40));
        g.fillRect(0, Fighter.GROUND_Y, W, H - Fighter.GROUND_Y);
        g.dispose();
        return im;
    }

    private void beginRound() {
        foes.clear();
        shots.clear();
        ultShots.clear();
        shotLock.clear();
        quota = 4 + round * 2;                              // jumlah musuh babak ini
        maxAlive = Math.min(9, 2 + round);                  // musuh di arena bersamaan
        spawned = 0;
        spawnTimer = 40;
        clearTimer = 0;
        p1.shield = shieldMax;                              // perisai muncul lagi tiap babak baru
        p1.energyRush = 0;
        lastShield = p1.shield;
        phase = Phase.INTRO;
        phaseTimer = 120;
        startKills = kills;
        startPoints = points;
        startFrames = totalFrames;
        startHp = p1.hp;
        saveError = "";
        c1.reset();
    }

    /** Tingkat "panas": naik tiap babak dan makin lama bermain. */
    private double heat() {
        return (round - 1) + totalFrames / 5400.0;          // +1 tiap 90 detik
    }

    private void spawnFoe() {
        double h = heat();
        boolean strong = round >= 3 && rnd.nextDouble() < Math.min(0.5, 0.10 + 0.03 * round);
        int power = Math.min(14, 2 + (int) (h * 1.0) + (strong ? 2 : 0));
        int speed = Math.min(7, 3 + (int) (h * 0.5));
        int defense = Math.min(7, 1 + (int) (h * 0.4));
        double hpm = 0.8 + 0.22 * h + (strong ? 0.8 : 0);
        int level = h < 1.5 ? 1 : (h < 4 ? 2 : 3);
        String name = strong ? "TIKUS BOS" : "TIKUS";
        CharacterData d = CharacterData.rat(name, strong ? 2 : 1, rnd.nextInt(3), power, speed, defense, hpm, level);
        boolean left = (spawned % 2 == 0) == rnd.nextBoolean();
        d.ratSkin = (round - 1) % 8;                        // skin tikus berganti tiap babak
        Fighter f = new Fighter(d, left ? 45 : Fighter.ARENA_W - 45, !left);
        f.facingRight = left;
        Foe foe = new Foe(f, level, strong ? 30 : 10);
        foe.ai.configure(false, strong);
        foes.add(foe);
        spawned++;
    }

    // ------------------------------------------------------------------ peningkatan
    private void pick(int i) {
        if (i == 0) {
            dmgPicks++;
            dmgMult = 1 + DMG_STEP * dmgPicks;
        } else if (i == 1) {
            hpPicks++;
            maxHp += HP_STEP;
            p1.hp += HP_STEP;
        } else {
            shieldPicks++;
            shieldMax += SHIELD_STEP;
        }
        Sfx.play("hit");
        round++;
        lastHp = p1.hp;
        trail = Math.max(trail, p1.hp);
        in.clearPressed();
        beginRound();
    }

    /** Perisai pecah: musuh sekitar terkena CC (stun), energi pemain terisi 4x lebih cepat selama 5 detik. */
    private void shieldBroken() {
        ringFx = 40;
        p1.energyRush = RUSH_FRAMES;
        for (Foe e : foes) {
            if (e.f.isDead()) continue;
            double d = e.f.x - p1.x;
            if (Math.abs(d) < 280) {
                e.f.stun(150);
                e.f.vx = d >= 0 ? 8 : -8;
            }
        }
        Sfx.play("block");
    }

    // ------------------------------------------------------------------ logika
    @Override
    public void onShow() {
        super.onShow();
        Sfx.music(true);
    }

    @Override
    public void onHide() {
        super.onHide();
        Sfx.music(false);
    }

    private int seconds() {
        return totalFrames / 60;
    }

    private int score() {
        return ScoreCalculator.survivalScore(points, round, seconds());
    }

    private void saveRun() {
        if (saved) return;
        saved = true;
        saveOk = false;
        if (!Account.isLoggedIn()) return;
        try {
            scoreCtrl.saveRun(Account.id(), hero.name, round, kills, seconds(), score());
            saveOk = true;
        } catch (DatabaseException e) {
            AppLog.warn("Skor tidak tersimpan", e);       // layar hasil menampilkan "skor tidak tersimpan"
        }
    }

    private void leave() {
        Sfx.stopAllVoices();
        Main.showScoreboard();
    }

    @Override
    protected void update() {
        if (in.wasPressed(KeyEvent.VK_F9)) Sfx.toggleMute();
        if (paused) {
            if (in.wasPressed(KeyEvent.VK_ESCAPE)) paused = false;
            else if (in.wasPressed(KeyEvent.VK_S) && phase != Phase.DEAD) saveAndQuit();
            else if (in.wasPressed(KeyEvent.VK_Q)) {
                if (phase != Phase.DEAD) saveRun();
                leave();
            }
            return;
        }
        if (in.wasPressed(KeyEvent.VK_ESCAPE) && phase != Phase.DEAD) {
            paused = true;
            return;
        }
        switch (phase) {
            case INTRO:
                c1.reset();
                step();
                if (--phaseTimer <= 0) phase = Phase.FIGHT;
                break;
            case FIGHT:
                totalFrames++;
                pc1.fill(c1);
                spawnLogic();
                step();
                afterStep();
                break;
            case UPGRADE:
                if (in.wasPressed(KeyEvent.VK_A, KeyEvent.VK_LEFT)) selCard = (selCard + 2) % 3;
                if (in.wasPressed(KeyEvent.VK_D, KeyEvent.VK_RIGHT)) selCard = (selCard + 1) % 3;
                if (in.wasPressed(KeyEvent.VK_1)) pick(0);
                else if (in.wasPressed(KeyEvent.VK_2)) pick(1);
                else if (in.wasPressed(KeyEvent.VK_3)) pick(2);
                else if (in.wasPressed(KeyEvent.VK_ENTER, KeyEvent.VK_F, KeyEvent.VK_SPACE)) pick(selCard);
                break;
            case DEAD:
                c1.reset();
                step();
                if (phaseTimer > 0) phaseTimer--;
                else if (in.wasPressed(KeyEvent.VK_ENTER, KeyEvent.VK_F, KeyEvent.VK_SPACE, KeyEvent.VK_ESCAPE)) leave();
                break;
        }
        if (trail > p1.hp) trail = Math.max(p1.hp, trail - 0.6);
        else trail = p1.hp;
        if (ringFx > 0) ringFx--;
    }

    private int alive() {
        int n = 0;
        for (Foe e : foes) if (!e.f.isDead()) n++;
        return n;
    }

    private void spawnLogic() {
        if (spawned >= quota) return;
        if (--spawnTimer > 0) return;
        if (alive() < maxAlive) {
            spawnFoe();
            // makin lama makin cepat musuh muncul
            spawnTimer = Math.max(30, 150 - round * 10 - totalFrames / 600);
        } else {
            spawnTimer = 20;
        }
    }

    private Fighter nearest() {
        Fighter best = null;
        double bd = 1e9;
        for (Foe e : foes) {
            if (e.f.isDead() || e.f.state == Fighter.State.DEFEAT) continue;
            double d = Math.abs(e.f.x - p1.x);
            if (d < bd) {
                bd = d;
                best = e.f;
            }
        }
        return best == null ? dummy : best;
    }

    // ATRIBUSI AI (Claude): perbaikan "skill tembus musuh": target skill = musuh pertama di jalur skill
    //   (shotLock + shotTarget) dibuat dengan bantuan AI.
    /** Musuh yang sudah terkena skill tertentu (supaya skill beruntun seperti semut tetap menempel di musuh yang sama). */
    private final java.util.Map<Projectile, Fighter> shotLock = new java.util.IdentityHashMap<>();

    /**
     * Target skill pemain = musuh pertama yang ada di jalur skill (di depan arah lajunya), BUKAN sekadar musuh
     * terdekat dari pemain. Dengan begitu skill tidak tembus musuh di depannya hanya karena ada musuh lain
     * (mis. yang melompat di belakang) yang lebih dekat dengan pemain.
     */
    private Fighter shotTarget(Projectile s) {
        Fighter lock = shotLock.get(s);
        if (lock != null && !lock.isDead() && lock.state != Fighter.State.DEFEAT) return lock;
        int dir = s.vx > 0 ? 1 : s.vx < 0 ? -1 : 0;
        Fighter best = null;
        double bd = 1e9;
        for (Foe e : foes) {
            Fighter f = e.f;
            if (f.isDead() || f.state == Fighter.State.DEFEAT) continue;
            if (dir != 0 && (f.x - s.x) * dir < -50) continue;      // sudah terlewati / di belakang skill
            double d = Math.abs(f.x - s.x);
            if (d < bd) {
                bd = d;
                best = f;
            }
        }
        return best == null ? dummy : best;
    }

    private void step() {
        boolean over = p1.isDead();
        Fighter foe1 = nearest();
        java.util.List<Fighter> aliveFoes = new java.util.ArrayList<>();      // untuk skill area (Podium Rakyat: semua musuh stun)
        for (Foe e : foes) if (!e.f.isDead() && e.f.state != Fighter.State.DEFEAT) aliveFoes.add(e.f);
        p1.allFoes = aliveFoes;
        dummy.x = -2000;
        int seq1 = foe1.lastHitSeq, shotsBefore = shots.size();
        p1.update(c1, foe1, shots);
        boolean inSkill = p1.state == Fighter.State.SKILL1 || p1.state == Fighter.State.SKILL2 || p1.state == Fighter.State.SKILL3;
        boolean ult = isUltimate(p1);
        for (int i = shotsBefore; i < shots.size(); i++) ultShots.put(shots.get(i), ult);   // tandai asal skill-nya
        if (inSkill && foe1 != dummy) {
            if (foe1.lastHitSeq != seq1) p1.skillLanded();              // skill kena musuh: +1,5 kotak energi
            skillSplash(foe1, seq1, ult);
        }
        for (Foe e : foes) {
            e.f.incomingMult = dmgMult;                         // peningkatan damage = musuh menerima lebih sakit
            if (over || p1.isDead()) e.c.reset();
            else e.ai.think(e.c, e.f, p1, shots, e.level);
            e.f.update(e.c, p1, shots);
        }
        // dorong agar tidak saling menembus
        for (int i = 0; i < foes.size(); i++) {
            Fighter a = foes.get(i).f;
            if (a.isDead()) continue;
            separate(p1, a, 36);
            for (int j = i + 1; j < foes.size(); j++) {
                Fighter b = foes.get(j).f;
                if (!b.isDead()) separate(a, b, 30);
            }
        }
        for (Iterator<Projectile> it = shots.iterator(); it.hasNext(); ) {
            Projectile s = it.next();
            Fighter tgt = s.owner == p1 ? shotTarget(s) : p1;
            int sq = tgt.lastHitSeq;
            s.update(tgt);
            if (s.owner == p1 && tgt != dummy && tgt.lastHitSeq != sq) {
                shotLock.put(s, tgt);                                   // sudah kena: tetap pada musuh ini
                p1.skillLanded();
            }
            if (s.owner == p1 && tgt != dummy) skillSplash(tgt, sq, ultShots.getOrDefault(s, false));
            if (!s.alive) {
                it.remove();
                ultShots.remove(s);
                shotLock.remove(s);
            }
        }
        // musuh tumbang
        for (Iterator<Foe> it = foes.iterator(); it.hasNext(); ) {
            Foe e = it.next();
            if (e.f.isDead()) {
                if (!e.counted) {
                    e.counted = true;
                    if (phase != Phase.DEAD) {
                        kills++;
                        points += e.points;
                    }
                }
                if (++e.dead > 50) it.remove();
            }
        }
    }

    /** Skill pamungkas: skill 3 (Mamang Gufron, Mulyono, FUF4F4, Kang DM, Paroro) atau skill 1 (Megachan, DR T1RT4). */
    private boolean isUltimate(Fighter f) {
        if (f.state == Fighter.State.SKILL3) return true;
        if (f.state == Fighter.State.SKILL1) return f.data.skillSet.equals("meg") || f.data.skillSet.equals("dr");
        return false;
    }

    /**
     * Skill yang mengenai satu tikus juga mengenai tikus lain (damage area, radius sekitar tikus yang kena).
     * Setiap tikus yang kena skill terkena stun; kalau sedang block, block-nya pecah (damage penuh + stun).
     * Skill pamungkas mengenai SEMUA tikus di arena dengan stun jauh lebih lama.
     */
    private void skillSplash(Fighter primary, int seqBefore, boolean ult) {
        if (primary.lastHitSeq == seqBefore) return;            // tidak kena apa-apa
        double dmg = primary.lastHitDmg, knock = primary.lastHitKnock;
        int dir = primary.lastHitDir, stun = Math.max(primary.lastHitStun, 45);
        if (primary.lastHitBlocked) primary.guardBreak(dmg, dir);
        primary.stun(ult ? 160 : stun);
        for (Foe e : foes) {
            Fighter f = e.f;
            if (f == primary || f.isDead() || f.state == Fighter.State.DEFEAT) continue;
            if (!ult && Math.abs(f.x - primary.x) > 320) continue;       // di luar radius area
            int sq = f.lastHitSeq;
            f.takeHit(dmg, dir, knock, stun);
            if (f.lastHitSeq == sq) continue;                           // menghindar (dash): tidak kena
            if (f.lastHitBlocked) f.guardBreak(dmg, dir);
            f.stun(ult ? 160 : stun);
            f.followAreaCC(primary);                    // Dr T1rt4 fase 3: semua ikut terbang / nyangkut
        }
    }

    private void separate(Fighter a, Fighter b, double min) {
        double dx = b.x - a.x;
        if (Math.abs(dx) < min && Math.abs(a.y - b.y) < 70) {
            double push = (min - Math.abs(dx)) / 2;
            if (dx >= 0) {
                a.x -= push;
                b.x += push;
            } else {
                a.x += push;
                b.x -= push;
            }
        }
    }

    private void afterStep() {
        // pemulihan darah: 2% / detik (per pilihan DARAH) bila 3 detik tidak terkena damage
        if (p1.hp < lastHp - 1e-6 || p1.shield < lastShield - 1e-6) sinceHit = 0;
        else sinceHit++;
        if (hpPicks > 0 && sinceHit >= REGEN_DELAY && p1.hp < maxHp) {
            p1.hp = Math.min(maxHp, p1.hp + maxHp * REGEN_PCT * hpPicks / 60.0);
        }
        lastHp = p1.hp;
        lastShield = p1.shield;

        if (p1.isDead()) {
            phase = Phase.DEAD;
            phaseTimer = 100;
            saveRun();
            in.clearPressed();
            return;
        }
        if (spawned >= quota && foes.isEmpty()) {
            if (++clearTimer > 50) {
                p1.hp = Math.min(maxHp, p1.hp + maxHp * HEAL_BETWEEN);
                lastHp = p1.hp;
                points += 0;
                selCard = 0;
                phase = Phase.UPGRADE;
                in.clearPressed();
            }
        }
    }

    // ------------------------------------------------------------------ gambar
    @Override
    protected void draw(Graphics2D g) {
        BufferedImage bf = bg != null ? bg.frame(tick) : null;
        if (bf != null) {
            Object oh = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(bf, 0, 0, W, H, null);
            if (oh != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oh);
        } else if (fallbackBg != null) {
            g.drawImage(fallbackBg, 0, 0, null);
        }
        // yang lebih jauh (lebih tinggi di layar) digambar dulu; pemain terakhir di depan
        for (Foe e : foes) FighterRenderer.draw(g, e.f, tick);
        FighterRenderer.draw(g, p1, tick);
        for (Projectile s : shots) s.draw(g, tick);
        for (Foe e : foes) {
            flash(g, e.f);
            if (!e.f.isDead() && e.f.state != Fighter.State.DEFEAT) foeBar(g, e);
        }
        flash(g, p1);
        drawShield(g);
        drawHud(g);
        if (phase == Phase.INTRO) banner(g, "BABAK " + round, phaseTimer > 60 ? "BERSIAP!" : "LAWAN!");
        if (phase == Phase.UPGRADE) drawUpgrade(g);
        if (phase == Phase.DEAD) drawDead(g);
        if (paused) drawPause(g);
    }

    private void foeBar(Graphics2D g, Foe e) {
        Fighter f = e.f;
        int w = 46, x = (int) f.x - w / 2, y = (int) (f.y - f.data.bodyH * 0.92 - 16);
        g.setColor(new Color(0, 0, 0, 190));
        g.fillRect(x - 1, y - 1, w + 2, 7);
        g.setColor(new Color(235, 60, 55));
        g.fillRect(x, y, (int) (w * Math.max(0, Math.min(100, f.hp)) / 100), 5);
        if (f.stunFx > 0 || f.hitStun > 40) {
            g.setFont(UI.font(10));
            g.setColor(new Color(255, 230, 90));
            UI.centerText(g, "CC", (int) f.x, y - 4);
        }
    }

    private void drawShield(Graphics2D g) {
        if (p1.shield > 0) {
            double k = Math.min(1.0, p1.shield / Math.max(1, shieldMax));
            int a = 70 + (int) (110 * k) + (p1.shieldFlash > 0 ? 60 : 0);
            double r = 52 + (p1.shieldFlash > 0 ? 5 : 0);
            Ellipse2D.Double o = new Ellipse2D.Double(p1.x - r * 0.75, p1.y - 52 - r, r * 1.5, r * 2);
            g.setColor(new Color(90, 200, 255, Math.min(255, a) / 3));
            g.fill(o);
            g.setStroke(new BasicStroke(3));
            g.setColor(new Color(150, 230, 255, Math.min(255, a)));
            g.draw(o);
            g.setStroke(new BasicStroke(1));
        }
        if (ringFx > 0) {
            double r = 40 + (40 - ringFx) * 7;
            g.setStroke(new BasicStroke(5));
            g.setColor(new Color(130, 220, 255, ringFx * 6));
            g.draw(new Ellipse2D.Double(p1.x - r, p1.y - 40 - r * 0.5, r * 2, r));
            g.setStroke(new BasicStroke(1));
        }
    }

    private void drawHud(Graphics2D g) {
        // potret + darah
        g.setColor(Color.BLACK);
        g.fillRoundRect(16, 10, 72, 72, 10, 10);
        FighterRenderer.drawPortrait(g, hero, 20, 14, 64, 64);
        g.setStroke(new BasicStroke(3));
        g.setColor(new Color(225, 45, 45));
        g.drawRoundRect(18, 12, 68, 68, 8, 8);
        g.setStroke(new BasicStroke(1));
        int x = 96, y = 24, w = 330, h = 24;
        g.setColor(Color.BLACK);
        g.fillRoundRect(x - 4, y - 4, w + 8, h + 8, 10, 10);
        g.setColor(new Color(50, 20, 25));
        g.fillRect(x, y, w, h);
        int tw = (int) (w * Math.max(0, Math.min(1, trail / maxHp)));
        int hw = (int) (w * Math.max(0, Math.min(1, p1.hp / maxHp)));
        g.setColor(new Color(255, 215, 60));
        g.fillRect(x, y, tw, h);
        g.setPaint(new GradientPaint(0, y, new Color(255, 80, 60), 0, y + h, new Color(200, 20, 20)));
        g.fillRect(x, y, hw, h);
        g.setPaint(null);
        g.setColor(new Color(255, 255, 255, 60));
        g.fillRect(x, y + 2, hw, h / 3);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(x - 4, y - 4, w + 8, h + 8, 10, 10);
        g.setStroke(new BasicStroke(1));
        g.setFont(UI.font(13));
        UI.outlineCenter(g, (int) Math.ceil(Math.max(0, p1.hp)) + " / " + (int) maxHp, x + w / 2, y + 18, Color.WHITE, Color.BLACK, 2);
        // perisai
        if (shieldMax > 0) {
            int sy = y + h + 8;
            g.setColor(Color.BLACK);
            g.fillRoundRect(x - 3, sy - 3, 206, 16, 8, 8);
            g.setColor(new Color(20, 40, 70));
            g.fillRect(x, sy, 200, 10);
            g.setColor(new Color(110, 215, 255));
            g.fillRect(x, sy, (int) (200 * p1.shield / shieldMax), 10);
            g.setFont(UI.font(11));
            g.setColor(Color.WHITE);
            g.drawString("PERISAI " + (int) Math.ceil(p1.shield) + "/" + (int) shieldMax, x + 210, sy + 10);
        }
        energyBar(g, 96, shieldMax > 0 ? 74 : 62);
        if (p1.energyRush > 0) {
            g.setFont(UI.font(12));
            g.setColor(new Color(130, 230, 255));
            g.drawString("ENERGI CEPAT " + (p1.energyRush / 60 + 1) + "s", 96, shieldMax > 0 ? 102 : 90);
        }
        // info kanan
        int rx = W - 16;
        g.setColor(new Color(8, 10, 24, 190));
        g.fillRoundRect(rx - 230, 10, 230, 86, 14, 14);
        g.setColor(new Color(255, 215, 40));
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(rx - 230, 10, 230, 86, 14, 14);
        g.setStroke(new BasicStroke(1));
        g.setFont(UI.font(20));
        UI.outlineCenter(g, "BABAK " + round, rx - 115, 36, new Color(255, 225, 90), Color.BLACK, 2);
        g.setFont(UI.font(12));
        g.setColor(Color.WHITE);
        g.drawString("WAKTU  " + String.format("%02d:%02d", seconds() / 60, seconds() % 60), rx - 218, 56);
        g.drawString("KILL  " + kills, rx - 112, 56);
        g.drawString("SKOR  " + score(), rx - 218, 74);
        g.drawString("SISA  " + (quota - spawned + alive()), rx - 112, 74);
        g.setFont(UI.font(10));
        g.setColor(new Color(200, 205, 235));
        g.drawString("DMG +" + (int) Math.round((dmgMult - 1) * 100) + "%  ·  REGEN x" + hpPicks + "  ·  PERISAI x" + shieldPicks, rx - 218, 90);
    }

    private void energyBar(Graphics2D g, int x, int y) {
        if (!p1.usesEnergy()) return;
        int bw = 22, bh = 10, gap = 3;
        for (int i = 0; i < 9; i++) {
            int bx = x + i * (bw + gap);
            g.setColor(new Color(8, 14, 36, 230));
            g.fillRoundRect(bx - 1, y - 1, bw + 2, bh + 2, 4, 4);
            double fill = Math.max(0, Math.min(1, p1.energy - i));
            if (fill > 0) {
                g.setPaint(new GradientPaint(0, y, new Color(130, 215, 255), 0, y + bh, new Color(30, 110, 235)));
                g.fillRoundRect(bx, y, Math.max(2, (int) Math.round(bw * fill)), bh, 3, 3);
                g.setPaint(null);
            }
            g.setColor(new Color(120, 170, 255, 110));
            g.drawRoundRect(bx - 1, y - 1, bw + 1, bh + 1, 4, 4);
        }
    }

    private void banner(Graphics2D g, String t, String sub) {
        g.setFont(UI.font(58));
        UI.fitOutlineCenter(g, t, W / 2, 230, 600, 58, new Color(255, 215, 40), Color.BLACK, 4);
        g.setFont(UI.font(26));
        UI.outlineCenter(g, sub, W / 2, 275, Color.WHITE, Color.BLACK, 3);
    }

    private void drawUpgrade(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 175));
        g.fillRect(0, 0, W, H);
        g.setFont(UI.font(40));
        UI.fitOutlineCenter(g, "BABAK " + round + " SELESAI!", W / 2, 80, 700, 40, new Color(255, 215, 40), Color.BLACK, 3);
        g.setFont(UI.font(16));
        g.setColor(Color.WHITE);
        UI.centerText(g, "PILIH SATU PENINGKATAN", W / 2, 118);
        g.setFont(UI.font(12));
        g.setColor(new Color(190, 235, 190));
        UI.centerText(g, "Darah pulih 15% · perisai muncul lagi di babak berikutnya", W / 2, 142);

        String[] title = {"DAMAGE", "DARAH", "PERTAHANAN"};
        Color[] col = {new Color(255, 110, 70), new Color(90, 220, 110), new Color(100, 200, 255)};
        String[][] lines = {
            {"Serangan karakter makin sakit.", "", "+25% damage", "(sekarang +" + (int) Math.round((dmgMult - 1) * 100) + "% -> +" + (int) Math.round((dmgMult - 1 + DMG_STEP) * 100) + "%)"},
            {"Darah maksimum +50", "(" + (int) maxHp + " -> " + (int) (maxHp + HP_STEP) + ")", "", "Pulih 2% darah / detik jika", "3 detik tidak terkena damage."},
            {"Perisai +50 (total " + (int) (shieldMax + SHIELD_STEP) + ").", "", "Jika perisai pecah:", "musuh sekitar terkena CC,", "energi 4x lebih cepat 5 detik."}
        };
        for (int i = 0; i < 3; i++) {
            Rectangle r = cards[i];
            boolean on = selCard == i;
            int lift = on ? -6 : 0;
            g.setPaint(new GradientPaint(0, r.y + lift, new Color(34, 30, 70), 0, r.y + r.height + lift, new Color(14, 12, 36)));
            g.fillRoundRect(r.x, r.y + lift, r.width, r.height, 20, 20);
            g.setPaint(null);
            g.setColor(on ? col[i] : new Color(col[i].getRed(), col[i].getGreen(), col[i].getBlue(), 120));
            g.setStroke(new BasicStroke(on ? 5 : 3));
            g.drawRoundRect(r.x, r.y + lift, r.width, r.height, 20, 20);
            g.setStroke(new BasicStroke(1));
            g.setFont(UI.font(26));
            UI.fitOutlineCenter(g, title[i], r.x + r.width / 2, r.y + lift + 50, r.width - 30, 26, col[i], Color.BLACK, 2);
            icon(g, i, r.x + r.width / 2, r.y + lift + 105, col[i]);
            g.setFont(UI.font(12));
            g.setColor(Color.WHITE);
            for (int k = 0; k < lines[i].length; k++) UI.centerText(g, lines[i][k], r.x + r.width / 2, r.y + lift + 170 + k * 18);
            g.setFont(UI.font(13));
            g.setColor(col[i]);
            UI.centerText(g, "[" + (i + 1) + "]", r.x + r.width / 2, r.y + lift + r.height - 14);
        }
        g.setFont(UI.font(13));
        g.setColor(new Color(235, 235, 250));
        UI.centerText(g, "A / D : PILIH      ENTER : AMBIL      1 2 3 : LANGSUNG", W / 2, 490);
    }

    private void icon(Graphics2D g, int type, int cx, int cy, Color c) {
        g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(c);
        if (type == 0) {            // pedang bersilang / bintang
            star(g, cx, cy, 30, 13, 6);
        } else if (type == 1) {     // hati
            Path2D.Double p = new Path2D.Double();
            p.moveTo(cx, cy + 26);
            p.curveTo(cx - 44, cy - 2, cx - 24, cy - 34, cx, cy - 12);
            p.curveTo(cx + 24, cy - 34, cx + 44, cy - 2, cx, cy + 26);
            g.fill(p);
        } else {                    // perisai
            Path2D.Double p = new Path2D.Double();
            p.moveTo(cx - 28, cy - 24);
            p.lineTo(cx + 28, cy - 24);
            p.lineTo(cx + 28, cy + 4);
            p.quadTo(cx + 24, cy + 24, cx, cy + 34);
            p.quadTo(cx - 24, cy + 24, cx - 28, cy + 4);
            p.closePath();
            g.fill(p);
            g.setColor(new Color(255, 255, 255, 140));
            g.drawLine(cx, cy - 16, cx, cy + 24);
        }
        g.setStroke(new BasicStroke(1));
    }

    private void drawDead(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 185));
        g.fillRect(0, 0, W, H);
        int pw = 560, ph = 340, px = (W - pw) / 2, py = (H - ph) / 2;
        g.setColor(new Color(14, 16, 34, 245));
        g.fillRoundRect(px, py, pw, ph, 22, 22);
        g.setColor(new Color(235, 60, 55));
        g.setStroke(new BasicStroke(4));
        g.drawRoundRect(px, py, pw, ph, 22, 22);
        g.setStroke(new BasicStroke(1));
        g.setFont(UI.font(48));
        UI.outlineCenter(g, "KALAH!", W / 2, py + 66, new Color(235, 60, 55), Color.BLACK, 3);
        g.setFont(UI.font(16));
        g.setColor(Color.WHITE);
        UI.centerText(g, hero.name + "  ·  " + Account.shownName(), W / 2, py + 96);
        String[] k = {"BABAK TERCAPAI", "MUSUH DIKALAHKAN", "WAKTU BERTAHAN", "SKOR AKHIR"};
        String[] v = {String.valueOf(round), String.valueOf(kills), String.format("%02d:%02d", seconds() / 60, seconds() % 60), String.valueOf(score())};
        for (int i = 0; i < 4; i++) {
            int yy = py + 140 + i * 36;
            g.setFont(UI.font(15));
            g.setColor(new Color(200, 205, 235));
            g.drawString(k[i], px + 90, yy);
            g.setFont(UI.font(i == 3 ? 24 : 18));
            g.setColor(i == 3 ? new Color(255, 215, 40) : Color.WHITE);
            g.drawString(v[i], px + pw - 90 - g.getFontMetrics().stringWidth(v[i]), yy);
        }
        g.setFont(UI.font(12));
        g.setColor(saveOk ? new Color(140, 255, 160) : new Color(255, 140, 120));
        UI.centerText(g, saveOk ? "Skor tersimpan ke papan skor." : "Skor GAGAL disimpan ke database.", W / 2, py + 295);
        if (phaseTimer == 0 && (tick / 25) % 2 == 0) {
            g.setFont(UI.font(16));
            UI.outlineCenter(g, "ENTER : PAPAN SKOR", W / 2, py + ph - 14, Color.WHITE, Color.BLACK, 2);
        }
    }

    private void drawPause(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 170));
        g.fillRect(0, 0, W, H);
        g.setFont(UI.font(48));
        UI.outlineCenter(g, "DIJEDA", W / 2, 220, new Color(255, 215, 40), Color.BLACK, 3);
        g.setFont(UI.font(18));
        UI.outlineCenter(g, "ESC : LANJUT", W / 2, 280, Color.WHITE, Color.BLACK, 2);
        UI.outlineCenter(g, "Q : MENYERAH & SIMPAN SKOR", W / 2, 314, Color.WHITE, Color.BLACK, 2);
        UI.outlineCenter(g, "S : SIMPAN & KELUAR (LANJUTKAN NANTI)", W / 2, 348, Color.WHITE, Color.BLACK, 2);
        if (!saveError.isEmpty()) UI.outlineCenter(g, saveError, W / 2, 390, new Color(255, 120, 110), Color.BLACK, 2);
    }

    private void flash(Graphics2D g, Fighter f) {
        if (f.hitFlash > 0) {
            double r = 10 + f.hitFlash * 4;
            g.setColor(new Color(255, 230, 80, 220));
            star(g, f.x, f.y - 55, r, r * 0.45, 8);
            g.setColor(new Color(255, 255, 255, 240));
            star(g, f.x, f.y - 55, r * 0.55, r * 0.25, 8);
        }
        if (f.blockFlash > 0) {
            int dir = f.facingRight ? 1 : -1;
            g.setStroke(new BasicStroke(5));
            g.setColor(new Color(120, 200, 255, 60 + f.blockFlash * 20));
            g.draw(new Ellipse2D.Double(f.x + dir * 12 - 22, f.y - 82, 44, 64));
            g.setStroke(new BasicStroke(1));
        }
    }

    private void star(Graphics2D g, double cx, double cy, double r1, double r2, int n) {
        Path2D.Double p = new Path2D.Double();
        for (int i = 0; i < n * 2; i++) {
            double a = Math.PI * i / n - Math.PI / 2;
            double r = (i % 2 == 0) ? r1 : r2;
            double px = cx + Math.cos(a) * r, py = cy + Math.sin(a) * r;
            if (i == 0) p.moveTo(px, py);
            else p.lineTo(px, py);
        }
        p.closePath();
        g.fill(p);
    }
}
