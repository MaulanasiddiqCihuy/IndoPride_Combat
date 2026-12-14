package game;

import util.AppLog;
import assets.Backdrop;
import assets.FighterRenderer;
import assets.Sfx;
import controller.Controls;
import controller.InputHandler;
import controller.PlayerController;
import entity.AIController;
import entity.Fighter;
import entity.Projectile;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.event.KeyEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import main.Main;
import logic.ExpRules;
import model.Adventure;
import model.CharacterData;
import model.Progress;
import model.Settings;
import ui.ScreenPanel;
import ui.UI;

/** Arena pertarungan: game loop, HUD, ronde (best of 3), dan efek visual. */
// ATRIBUSI AI (Claude): tambahan AI di kelas ini: menu akhir pertandingan, EXP Petualangan, ExpRules.
public class BattlePanel extends ScreenPanel {

    private enum Phase { INTRO, FIGHT, ROUND_END, MATCH_END, ADV_RESULT }

    private static final int ROUND_SECONDS = 60, WIN_TARGET = 2;

    private final InputHandler in;
    private final PlayerController pc1, pc2;
    private final Controls c1 = new Controls(), c2 = new Controls();
    private final AIController ai = new AIController();
    private final List<Projectile> shots = new ArrayList<>();
    private BufferedImage background = makeBackground(0);
    private int bgTheme = 0;                            // tema latar bergerak (Ambient)
    private Backdrop.Bg arena;                          // latar gambar (peta pilihan), null = latar buatan kode
    private String mapId = "theme0";
    private boolean training;                           // mode latihan melawan dummy

    private CharacterData d1, d2;
    private Fighter p1, p2, roundWinner;
    private boolean vsCpu;
    private int wins1, wins2, round, phaseTimer, timeLeft;
    private Phase phase = Phase.INTRO;
    private String banner = "";
    private double trail1 = 100, trail2 = 100;

    // ---- mode Petualangan ----
    private static final int ADV_SECONDS = 75;        // batas waktu tiap pertarungan
    private static final double ADV_HEAL = 100;       // HP pulih antar pertarungan (100 = penuh)
    private boolean adventure;
    private Adventure.Chapter chapter;
    private int step;                                 // pertarungan ke-berapa (0..3, 3 = bos)
    private double carryHp = 100;
    private boolean advVictory;
    private int expGained, levelStart;                // EXP yang didapat di babak ini + level saat babak dimulai
    private CharacterData rewardData;                 // karakter baru yang didapat (null jika tidak ada)
    private Fighter rewardFighter;
    private String resultNote = "";
    private final BufferedImage[] themeBg = new BufferedImage[3];

    public BattlePanel(InputHandler in) {
        this.in = in;
        pc1 = PlayerController.player1(in);
        pc2 = PlayerController.player2(in);
        backAction = this::exitBattle;
        backX = 10;
        backY = 498;
        java.awt.event.MouseAdapter ma = new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(java.awt.event.MouseEvent e) {
                onPress(toLogical(e.getPoint()));
            }

            @Override
            public void mouseDragged(java.awt.event.MouseEvent e) {
                java.awt.geom.Point2D.Double p = toLogical(e.getPoint());
                if (stickOn) moveStick(p);
                if (menuOpen) hoverMenu(p);
            }

            @Override
            public void mouseMoved(java.awt.event.MouseEvent e) {
                if (menuOpen) hoverMenu(toLogical(e.getPoint()));
                else if (phase == Phase.MATCH_END) endHover(toLogical(e.getPoint()));
            }

            @Override
            public void mouseReleased(java.awt.event.MouseEvent e) {
                stickOn = false;
                stickX = stickY = 0;
                java.util.Arrays.fill(btn, false);
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    // ATRIBUSI AI (Claude): menu akhir pertandingan (ULANGI / LANJUT / KELUAR) ditulis dengan bantuan AI.
    // ------------------------------------------------------------------ menu akhir pertandingan
    private int endSel = 0;
    private static final String[] END_BTN = {"ULANGI", "LANJUT", "KELUAR"};
    private static final java.awt.Rectangle[] END_R = {
        new java.awt.Rectangle(164, 345, 200, 46), new java.awt.Rectangle(380, 345, 200, 46), new java.awt.Rectangle(596, 345, 200, 46)};

    private void endAct() {
        switch (endSel) {
            case 0:
                start(d1, d2, vsCpu);                              // ulangi dengan karakter & peta yang sama
                break;
            case 1:
                Main.openSelect(vsCpu ? model.GameMode.VS_CPU : model.GameMode.LOCAL);   // kembali pilih karakter
                break;
            default:
                Main.showMenu();                                   // kembali ke menu awal
        }
    }

    private void endHover(java.awt.geom.Point2D.Double p) {
        for (int i = 0; i < END_R.length; i++) if (END_R[i].contains(p)) endSel = i;
    }

    private void drawEndMenu(Graphics2D g) {
        for (int i = 0; i < END_R.length; i++) {
            java.awt.Rectangle r = END_R[i];
            UI.imageButton(g, UI.RECT, r.x, r.y - 4, r.width, r.height + 8, END_BTN[i], 24, endSel == i, true);
        }
        g.setFont(UI.font(11));
        UI.outlineCenter(g, "A / D : PILIH     ENTER : OK", W / 2, 420, Color.WHITE, Color.BLACK, 1);
    }

    private void exitBattle() {
        menuOpen = false;
        if (adventure) Main.showAdventure();
        else Main.showMenu();
    }

    // ------------------------------------------------------------------ menu setting & kontrol analog
    private boolean menuOpen;
    private int menuSel;
    private static final String[] MENU = {"MUSIK", "EFEK SUARA", "SUARA SKILL", "GERAK HALUS", "KONTROL ANALOG", "LANJUTKAN", "KELUAR PERTANDINGAN"};
    private static final java.awt.Rectangle GEAR = new java.awt.Rectangle(842, 498, 108, 28);
    private static final int MX = 280, MY = 96, MW = 400, ROW_Y = 150, ROW_H = 38;
    private boolean stickOn;
    private double stickX, stickY;
    private static final int STICK_X = 120, STICK_Y = 425, STICK_R = 58;
    private final boolean[] btn = new boolean[6];            // pukul, tendang, G, H, T, blok
    private static final int[][] BTN = {{770, 455, 28}, {840, 455, 28}, {740, 398, 24}, {800, 398, 24}, {860, 398, 24}, {906, 452, 24}};
    private static final String[] BTN_NAME = {"PUKUL", "TENDANG", "G", "H", "T", "BLOK"};

    private void openMenu(boolean open) {
        menuOpen = open;
        menuSel = 0;
        stickOn = false;
        stickX = stickY = 0;
        java.util.Arrays.fill(btn, false);
        in.clearPressed();
    }

    private void hoverMenu(java.awt.geom.Point2D.Double p) {
        for (int i = 0; i < MENU.length; i++) {
            if (p.x >= MX + 20 && p.x <= MX + MW - 20 && p.y >= ROW_Y + i * ROW_H && p.y <= ROW_Y + i * ROW_H + ROW_H - 4) menuSel = i;
        }
    }

    private void onPress(java.awt.geom.Point2D.Double p) {
        if (!menuOpen && phase == Phase.MATCH_END) {
            for (int i = 0; i < END_R.length; i++) if (END_R[i].contains(p)) {
                endSel = i;
                endAct();
                return;
            }
        }
        if (menuOpen) {
            hoverMenu(p);
            if (p.x < MX || p.x > MX + MW || p.y < MY || p.y > ROW_Y + MENU.length * ROW_H + 10) return;
            if (p.y >= ROW_Y && p.y <= ROW_Y + MENU.length * ROW_H) menuAdjust(p.x > MX + MW / 2 ? 1 : -1, true);
            return;
        }
        if (GEAR.contains(p)) {
            openMenu(true);
            return;
        }
        if (!Settings.analog) return;
        if (Math.hypot(p.x - STICK_X, p.y - STICK_Y) <= STICK_R + 40) {
            stickOn = true;
            moveStick(p);
            return;
        }
        for (int i = 0; i < BTN.length; i++) {
            if (Math.hypot(p.x - BTN[i][0], p.y - BTN[i][1]) <= BTN[i][2] + 6) btn[i] = true;
        }
    }

    private void moveStick(java.awt.geom.Point2D.Double p) {
        double dx = (p.x - STICK_X) / STICK_R, dy = (p.y - STICK_Y) / STICK_R;
        double m = Math.hypot(dx, dy);
        if (m > 1) {
            dx /= m;
            dy /= m;
        }
        stickX = dx;
        stickY = dy;
    }

    /** Menerapkan stick & tombol layar ke kontrol Player 1. */
    private void applyTouch(Controls c) {
        if (stickOn) {
            if (Math.abs(stickX) > 0.18) {
                c.axis = stickX;
                if (stickX < 0) c.left = true;
                else c.right = true;
            }
            if (stickY < -0.6) c.jump = true;
        }
        c.attack |= btn[0];
        c.kick |= btn[1];
        c.skill1 |= btn[2];
        c.skill2 |= btn[3];
        c.skill3 |= btn[4];
        c.block |= btn[5];
    }

    /** dir = -1 / +1 untuk slider & saklar; dari klik pada baris aksi (Lanjutkan / Keluar) langsung dijalankan. */
    private void menuAdjust(int dir, boolean click) {
        switch (menuSel) {
            case 0: Settings.musicVol = Math.max(0, Math.min(10, Settings.musicVol + dir)); Settings.apply(); Settings.save(); break;
            case 1: Settings.sfxVol = Math.max(0, Math.min(10, Settings.sfxVol + dir)); Settings.apply(); Settings.save(); break;
            case 2: Settings.voiceVol = Math.max(0, Math.min(10, Settings.voiceVol + dir)); Settings.apply(); Settings.save(); break;
            case 3: Settings.smooth = !Settings.smooth; Settings.save(); break;
            case 4: Settings.analog = !Settings.analog; Settings.save(); break;
            case 5: if (click) openMenu(false); break;
            default: if (click) exitBattle(); break;
        }
    }

    private void updateMenu() {
        int n = MENU.length;
        if (in.wasPressed(KeyEvent.VK_W, KeyEvent.VK_UP)) menuSel = (menuSel + n - 1) % n;
        if (in.wasPressed(KeyEvent.VK_S, KeyEvent.VK_DOWN)) menuSel = (menuSel + 1) % n;
        if (in.wasPressed(KeyEvent.VK_A, KeyEvent.VK_LEFT)) menuAdjust(-1, false);
        if (in.wasPressed(KeyEvent.VK_D, KeyEvent.VK_RIGHT)) menuAdjust(1, false);
        if (in.wasPressed(KeyEvent.VK_ENTER, KeyEvent.VK_SPACE)) {
            if (menuSel == 5) openMenu(false);
            else if (menuSel == 6) exitBattle();
            else if (menuSel >= 3) menuAdjust(1, false);
        }
    }

    private void drawMenu(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 170));
        g.fillRect(0, 0, W, H);
        int h = ROW_Y + MENU.length * ROW_H + 24 - MY;
        g.setColor(new Color(6, 33, 33, 245));
        g.fillRoundRect(MX, MY, MW, h, 18, 18);
        g.setColor(new Color(143, 220, 221));
        g.setStroke(new BasicStroke(3));
        g.drawRoundRect(MX, MY, MW, h, 18, 18);
        g.setStroke(new BasicStroke(1));
        g.setFont(UI.font(26));
        UI.outlineCenter(g, "SETTING", W / 2, MY + 38, new Color(143, 220, 221), Color.BLACK, 3);
        for (int i = 0; i < MENU.length; i++) {
            int y = ROW_Y + i * ROW_H;
            boolean on = i == menuSel;
            g.setColor(on ? new Color(143, 220, 221, 70) : new Color(226, 246, 246, 18));
            g.fillRoundRect(MX + 20, y, MW - 40, ROW_H - 4, 10, 10);
            if (on) {
                g.setColor(new Color(143, 220, 221));
                g.drawRoundRect(MX + 20, y, MW - 40, ROW_H - 4, 10, 10);
            }
            g.setFont(UI.font(15));
            g.setColor(on ? new Color(143, 220, 221) : Color.WHITE);
            g.drawString(MENU[i], MX + 36, y + 23);
            String val = null;
            if (i <= 2) {
                int v = i == 0 ? Settings.musicVol : i == 1 ? Settings.sfxVol : Settings.voiceVol;
                int bx = MX + 210;
                for (int k = 0; k < 10; k++) {
                    g.setColor(k < v ? new Color(90, 190, 255) : new Color(22, 94, 96));
                    g.fillRoundRect(bx + k * 13, y + 9, 10, 16, 3, 3);
                }
            } else if (i == 3 || i == 4) {
                boolean v = i == 3 ? Settings.smooth : Settings.analog;
                val = v ? "ON" : "OFF";
                g.setColor(v ? new Color(110, 230, 130) : new Color(200, 110, 110));
                g.drawString(val, MX + MW - 36 - g.getFontMetrics().stringWidth(val), y + 23);
            }
        }
        g.setFont(UI.font(11));
        g.setColor(new Color(200, 205, 230));
        UI.centerText(g, "W/S : PILIH    A/D : UBAH    ENTER : OK    ESC : LANJUT", W / 2, ROW_Y + MENU.length * ROW_H + 14);
    }

    private void drawTouch(Graphics2D g) {
        // tombol setting (tombol bergambar)
        UI.imageButton(g, UI.RECT, GEAR.x, GEAR.y - 2, GEAR.width, GEAR.height + 6, "SETTING", 14, false, true);
        if (!Settings.analog) return;
        g.setColor(new Color(255, 255, 255, 40));
        g.fillOval(STICK_X - STICK_R, STICK_Y - STICK_R, STICK_R * 2, STICK_R * 2);
        g.setColor(new Color(255, 255, 255, 110));
        g.drawOval(STICK_X - STICK_R, STICK_Y - STICK_R, STICK_R * 2, STICK_R * 2);
        int kx = (int) (STICK_X + stickX * STICK_R), ky = (int) (STICK_Y + stickY * STICK_R);
        g.setColor(new Color(255, 215, 40, stickOn ? 230 : 150));
        g.fillOval(kx - 24, ky - 24, 48, 48);
        g.setFont(UI.font(11));
        for (int i = 0; i < BTN.length; i++) {
            g.setColor(btn[i] ? new Color(255, 215, 40, 220) : new Color(255, 255, 255, 60));
            g.fillOval(BTN[i][0] - BTN[i][2], BTN[i][1] - BTN[i][2], BTN[i][2] * 2, BTN[i][2] * 2);
            g.setColor(new Color(255, 255, 255, 140));
            g.drawOval(BTN[i][0] - BTN[i][2], BTN[i][1] - BTN[i][2], BTN[i][2] * 2, BTN[i][2] * 2);
            g.setColor(btn[i] ? Color.BLACK : Color.WHITE);
            UI.centerText(g, BTN_NAME[i], BTN[i][0], BTN[i][1] + 4);
        }
    }

    /** Mulai pertandingan baru di peta tertentu (dipanggil dari Main sebelum layar ditampilkan). */
    public void start(CharacterData a, CharacterData b, boolean vsComputer, String map) {
        adventure = false;
        training = false;
        applyMap(map);
        d1 = a;
        d2 = b;
        vsCpu = vsComputer;
        wins1 = wins2 = 0;
        round = 1;
        startRound();
    }

    /** Mulai ulang dengan peta yang sama. */
    public void start(CharacterData a, CharacterData b, boolean vsComputer) {
        start(a, b, vsComputer, mapId);
    }

    /** Mode Latihan: melawan dummy yang diam, darah & energi pemain terisi lagi otomatis. */
    public void startTraining(CharacterData hero) {
        adventure = false;
        training = true;
        applyMap("theme0");
        d1 = hero;
        d2 = CharacterData.rat("DUMMY", 1, 0, 1, 3, 1, 3.0, 0);
        vsCpu = false;
        wins1 = wins2 = 0;
        round = 1;
        startRound();
    }

    /** id "themeN" = latar buatan kode; selain itu = gambar di assets/arenas (jika ada). */
    private void applyMap(String id) {
        mapId = id == null ? "theme0" : id;
        arena = null;
        int theme = 0;
        if (mapId.startsWith("theme")) {
            try {
                theme = Math.max(0, Math.min(2, Integer.parseInt(mapId.substring(5))));
            } catch (NumberFormatException e) {
                AppLog.fine("Id tema peta tidak valid, memakai tema 0", e);
            }
        } else {
            arena = Backdrop.load(mapId);
        }
        if (themeBg[theme] == null) themeBg[theme] = makeBackground(theme);
        background = themeBg[theme];
        bgTheme = theme;
    }

    private void startRound() {
        p1 = new Fighter(d1, 250, true);
        p2 = new Fighter(d2, 710, false);
        shots.clear();
        ai.reset();
        ai.configure(true, true);
        trail1 = trail2 = 100;
        timeLeft = ROUND_SECONDS * 60;
        roundWinner = null;
        phase = Phase.INTRO;
        phaseTimer = 150;
        c1.reset();
        c2.reset();
    }

    // ------------------------------------------------------------------ petualangan
    /** Mulai satu babak Petualangan: 3 pertarungan melawan tikus kroco, lalu 1 melawan tikus bos. */
    public void startAdventure(CharacterData hero, Adventure.Chapter ch) {
        adventure = true;
        training = false;
        arena = Backdrop.load(Adventure.bgId(ch));       // latar animasi sesuai nama lokasi babak
        chapter = ch;
        d1 = hero;
        vsCpu = true;
        step = 0;
        carryHp = 100;
        advVictory = false;
        expGained = 0;
        levelStart = Progress.level();
        rewardData = null;
        rewardFighter = null;
        int theme = Adventure.maps().get(ch.map).theme;
        if (themeBg[theme] == null) themeBg[theme] = makeBackground(theme);
        background = themeBg[theme];
        bgTheme = theme;
        beginFight();
    }

    private boolean isBossFight() {
        return adventure && step == Adventure.FIGHTS_PER_CHAPTER - 1;
    }

    private void beginFight() {
        d2 = Adventure.enemy(chapter, step);
        p1 = new Fighter(d1, 250, true);
        p1.hp = carryHp;
        p2 = new Fighter(d2, 710, false);
        shots.clear();
        ai.reset();
        ai.configure(false, d2.ratKind == 2);   // tikus hanya memukul; bos boleh menyerbu dengan tongkat
        trail1 = p1.hp;
        trail2 = 100;
        timeLeft = ADV_SECONDS * 60;
        roundWinner = null;
        phase = Phase.INTRO;
        phaseTimer = 150;
        c1.reset();
        c2.reset();
    }

    // ATRIBUSI AI (Claude): pemberian EXP di Petualangan (rumus ada di logic.ExpRules) dibuat dengan bantuan AI.
    /** EXP hanya didapat dari kemenangan di mode Petualangan. */
    private void giveExp(int amount) {
        expGained += amount;
        Progress.addExp(amount);
    }

    private void advAfterFight() {
        if (roundWinner == p1) {
            boolean bossWin = step >= Adventure.FIGHTS_PER_CHAPTER - 1;
            giveExp(ExpRules.fightReward(bossWin, chapter.number));
            if (bossWin) {
                giveExp(ExpRules.clearBonus(!Progress.isCleared(chapter)));          // bonus menamatkan babak (lebih besar saat pertama kali)
            }
            if (step >= Adventure.FIGHTS_PER_CHAPTER - 1) {
                advVictory = true;
                String reward = Progress.complete(chapter);
                rewardData = null;
                if (reward != null) {
                    for (CharacterData d : CharacterData.roster()) if (d.id().equals(reward)) rewardData = d;
                }
                if (rewardData != null) {
                    rewardFighter = new Fighter(rewardData, 0, true);
                    rewardFighter.state = Fighter.State.VICTORY;
                    resultNote = "NEW FIGHTER UNLOCKED!";
                } else if (chapter.rewardId != null) {
                    resultNote = "REWARD ALREADY OWNED";
                } else {
                    resultNote = "THE HARBOR IS FREE AGAIN!";
                }
                phase = Phase.ADV_RESULT;
                in.clearPressed();
            } else {
                step++;
                carryHp = Math.min(100, p1.hp + ADV_HEAL);
                beginFight();
            }
        } else {
            advVictory = false;
            phase = Phase.ADV_RESULT;
            in.clearPressed();
        }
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

    @Override
    protected void update() {
        if (in.wasPressed(KeyEvent.VK_F9)) Sfx.toggleMute();   // mute / unmute suara
        if (in.wasPressed(KeyEvent.VK_ESCAPE)) {
            openMenu(!menuOpen);
            return;
        }
        if (menuOpen) {                                       // permainan dijeda saat menu setting terbuka
            updateMenu();
            return;
        }
        switch (phase) {
            case INTRO:
                c1.reset();
                c2.reset();
                stepFighters();
                if (--phaseTimer <= 0) phase = Phase.FIGHT;
                break;
            case FIGHT:
                pc1.fill(c1);
                if (Settings.analog) applyTouch(c1);
                if (training) c2.reset();
                else if (vsCpu) ai.think(c2, p2, p1, shots, adventure ? d2.aiLevel : Settings.aiLevel);
                else pc2.fill(c2);
                stepFighters();
                if (training) {
                    if (p1.hp < 40) p1.hp = Fighter.MAX_HP;           // latihan tidak pernah selesai
                    if (p2.hp < 40) p2.hp = Fighter.MAX_HP;
                    p1.energy = Math.max(p1.energy, 5);
                    break;
                }
                timeLeft--;
                checkEnd();
                break;
            case ROUND_END:
                c1.reset();
                c2.reset();
                stepFighters();
                if (--phaseTimer <= 0) {
                    if (adventure) {
                        advAfterFight();
                    } else if (wins1 >= WIN_TARGET || wins2 >= WIN_TARGET) {
                        phase = Phase.MATCH_END;
                        endSel = 0;
                        in.clearPressed();
                    } else {
                        round++;
                        startRound();
                    }
                }
                break;
            case MATCH_END:
                c1.reset();
                c2.reset();
                stepFighters();
                if (in.wasPressed(KeyEvent.VK_A, KeyEvent.VK_LEFT)) endSel = (endSel + END_BTN.length - 1) % END_BTN.length;
                else if (in.wasPressed(KeyEvent.VK_D, KeyEvent.VK_RIGHT)) endSel = (endSel + 1) % END_BTN.length;
                else if (in.wasPressed(KeyEvent.VK_ENTER, KeyEvent.VK_F, KeyEvent.VK_SPACE)) endAct();
                break;
            case ADV_RESULT:
                c1.reset();
                c2.reset();
                stepFighters();
                if (in.wasPressed(KeyEvent.VK_ENTER, KeyEvent.VK_F, KeyEvent.VK_SPACE)) {
                    if (advVictory) Main.showAdventure();
                    else startAdventure(d1, chapter);
                }
                break;
        }
        if (trail1 > p1.hp) trail1 = Math.max(p1.hp, trail1 - 0.5);
        if (trail2 > p2.hp) trail2 = Math.max(p2.hp, trail2 - 0.5);
    }

    private static boolean inSkill(Fighter f) {
        return f.state == Fighter.State.SKILL1 || f.state == Fighter.State.SKILL2 || f.state == Fighter.State.SKILL3;
    }

    private void stepFighters() {
        int hs1 = p2.lastHitSeq, hs2 = p1.lastHitSeq;
        p1.update(c1, p2, shots);
        p2.update(c2, p1, shots);
        if (p2.lastHitSeq != hs1 && inSkill(p1)) p1.skillLanded();     // skill kena musuh: +1,5 kotak energi
        if (p1.lastHitSeq != hs2 && inSkill(p2)) p2.skillLanded();

        // dorong agar tidak saling menembus
        double dx = p2.x - p1.x;
        if (Math.abs(dx) < 36 && Math.abs(p1.y - p2.y) < 70) {
            double push = (36 - Math.abs(dx)) / 2;
            if (dx >= 0) {
                p1.x -= push;
                p2.x += push;
            } else {
                p1.x += push;
                p2.x -= push;
            }
        }
        for (Iterator<Projectile> it = shots.iterator(); it.hasNext(); ) {
            Projectile s = it.next();
            Fighter tgt = s.owner == p1 ? p2 : p1;
            int sq = tgt.lastHitSeq;
            s.update(tgt);
            if (tgt.lastHitSeq != sq) s.owner.skillLanded();
            if (!s.isActive()) it.remove();
        }
    }

    private void checkEnd() {
        boolean k1 = p1.isDead(), k2 = p2.isDead();
        if (!k1 && !k2 && timeLeft > 0) return;

        Fighter winner = null;
        if (k1 && !k2) winner = p2;
        else if (k2 && !k1) winner = p1;
        else if (!k1 && !k2) {
            if (Math.ceil(p1.hp) > Math.ceil(p2.hp)) winner = p1;
            else if (Math.ceil(p2.hp) > Math.ceil(p1.hp)) winner = p2;
        }
        phase = Phase.ROUND_END;
        phaseTimer = 170;
        roundWinner = winner;
        if (winner == null) {
            banner = "DRAW";
        } else {
            banner = (!k1 && !k2) ? "TIME UP" : "K.O.";
            Fighter loser = (winner == p1) ? p2 : p1;
            winner.setVictory();
            if (!loser.isDead()) loser.setDefeat();
            if (winner == p1) wins1++;
            else wins2++;
        }
    }

    // ------------------------------------------------------------------ gambar
    @Override
    protected void draw(Graphics2D g) {
        java.awt.image.BufferedImage arenaImg = arena != null ? arena.frame(tick) : null;
        if (arenaImg != null) g.drawImage(arenaImg, 0, 0, W, H, null);
        else g.drawImage(background, 0, 0, null);
        if (arenaImg == null) Ambient.back(g, tick, bgTheme, W, H);               // daun / awan / debu / kabut bergerak

        // yang sedang terkena digambar di depan
        FighterRenderer.draw(g, p1, tick);
        FighterRenderer.draw(g, p2, tick);
        for (Projectile s : shots) s.draw(g, tick);
        if (arenaImg == null) Ambient.front(g, tick, bgTheme, W, H);
        flash(g, p1);
        flash(g, p2);

        if (isBossFight()) {                                  // suasana tegang saat melawan bos
            int a = 26 + (int) (14 * Math.sin(tick * 0.08));
            g.setPaint(new GradientPaint(0, 0, new Color(150, 0, 10, a + 20), 0, H, new Color(60, 0, 0, a)));
            g.fillRect(0, 0, W, H);
        }
        drawHud(g);
        drawBanner(g);
        if (phase == Phase.MATCH_END && !menuOpen) drawEndMenu(g);
        drawTouch(g);
        if (menuOpen) drawMenu(g);
        if (phase == Phase.ADV_RESULT) drawAdvResult(g);
    }

    private void drawAdvResult(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 170));
        g.fillRect(0, 0, W, H);
        int pw = 620, ph = advVictory ? (rewardData != null ? 432 : 280) : (expGained > 0 ? 376 : 330);
        int px = (W - pw) / 2, py = (H - ph) / 2;
        Color main = advVictory ? new Color(143, 220, 221) : new Color(235, 60, 55);
        g.setColor(new Color(6, 32, 33, 245));
        g.fillRoundRect(px, py, pw, ph, 22, 22);
        g.setColor(main);
        g.setStroke(new BasicStroke(4));
        g.drawRoundRect(px, py, pw, ph, 22, 22);
        g.setStroke(new BasicStroke(1));

        g.setFont(UI.font(48));
        UI.outlineCenter(g, advVictory ? "CHAPTER CLEAR!" : "DEFEATED", W / 2, py + 62, main, Color.BLACK, 3);
        g.setFont(UI.font(15));
        g.setColor(new Color(210, 210, 230));
        UI.centerText(g, "CHAPTER " + chapter.label() + "  -  " + chapter.name, W / 2, py + 90);

        if (advVictory) {
            g.setFont(UI.font(18));
            UI.outlineCenter(g, resultNote, W / 2, py + 130, Color.WHITE, Color.BLACK, 2);
            if (rewardData != null) {
                int bx = W / 2 - 60, by = py + 146;
                g.setColor(Color.BLACK);
                g.fillRoundRect(bx - 4, by - 4, 128, 128, 14, 14);
                FighterRenderer.drawPortrait(g, rewardData, bx, by, 120, 120);
                g.setColor(main);
                g.setStroke(new BasicStroke(3));
                g.drawRoundRect(bx - 2, by - 2, 124, 124, 12, 12);
                g.setStroke(new BasicStroke(1));
                FighterRenderer.drawScaled(g, rewardFighter, tick, bx - 130, by + 128, 1.0);
                FighterRenderer.drawScaled(g, rewardFighter, tick, bx + 250, by + 128, 1.0);
                g.setFont(UI.font(30));
                UI.outlineCenter(g, rewardData.name, W / 2, py + 306, Color.WHITE, rewardData.color.darker(), 3);
                g.setFont(UI.font(12));
                g.setColor(new Color(210, 210, 225));
                UI.centerText(g, rewardData.noSkills ? "Skill segera hadir" : rewardData.skill1Name + " / " + rewardData.skill2Name + (rewardData.skill3Name.isEmpty() ? "" : " / " + rewardData.skill3Name), W / 2, py + 326);
                drawExpGain(g, py + 352);
            } else {
                drawExpGain(g, py + 168);
            }
        } else {
            g.setFont(UI.font(18));
            UI.outlineCenter(g, "The rats were too strong this time...", W / 2, py + 150, Color.WHITE, Color.BLACK, 2);
            g.setFont(UI.font(14));
            g.setColor(new Color(210, 210, 230));
            UI.centerText(g, "Fight " + (step + 1) + " of " + Adventure.FIGHTS_PER_CHAPTER
                    + (isBossFight() ? "  (BOSS)" : ""), W / 2, py + 185);
            FighterRenderer.drawScaled(g, p2, tick, W / 2, py + 285, 1.0);
            if (expGained > 0) drawExpGain(g, py + 306);
        }
        g.setFont(UI.font(16));
        if ((tick / 25) % 2 == 0) {
            UI.outlineCenter(g, advVictory ? "ENTER / F : CONTINUE" : "ENTER / F : RETRY        ESC : SETTING",
                    W / 2, py + ph - 20, Color.WHITE, Color.BLACK, 2);
        }
    }

    // ATRIBUSI AI (Claude): tampilan EXP/level di layar hasil Petualangan dibuat dengan bantuan AI.
    /** Baris "+N EXP" + bar level (dan tulisan LEVEL UP bila naik level) di layar hasil petualangan. */
    private void drawExpGain(Graphics2D g, int y) {
        int lv = Progress.level();
        g.setFont(UI.font(14));
        g.setColor(new Color(143, 220, 221));
        String t = "+" + expGained + " EXP";
        if (lv > levelStart) t += "     LEVEL UP!  LV." + levelStart + "  >  LV." + lv;
        UI.centerText(g, t, W / 2, y);
        int bw = 300, bh = 12, bx = W / 2 - bw / 2, by = y + 10;
        g.setColor(new Color(15, 67, 69));
        g.fillRoundRect(bx, by, bw, bh, bh, bh);
        double f = Progress.expInLevel() / (double) Progress.expToNext(lv);
        g.setColor(new Color(214, 184, 112));
        g.fillRoundRect(bx, by, Math.max(bh, (int) (bw * f)), bh, bh, bh);
        g.setFont(UI.font(10));
        g.setColor(new Color(200, 206, 226));
        g.drawString("LV." + lv, bx, by + bh + 14);
        String r = Progress.expInLevel() + " / " + Progress.expToNext(lv);
        g.drawString(r, bx + bw - g.getFontMetrics().stringWidth(r), by + bh + 14);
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
            double a = Math.PI * i / n;
            double r = (i % 2 == 0) ? r1 : r2;
            double px = cx + Math.cos(a) * r, py = cy + Math.sin(a) * r;
            if (i == 0) p.moveTo(px, py);
            else p.lineTo(px, py);
        }
        p.closePath();
        g.fill(p);
    }

    private void drawClouds(Graphics2D g) {
        g.setColor(new Color(255, 255, 255, 190));
        for (int i = 0; i < 4; i++) {
            double cx = ((i * 300 + tick * 0.15) % 1200) - 120;
            double cy = 50 + (i % 2) * 40;
            g.fill(new Ellipse2D.Double(cx, cy, 90, 26));
            g.fill(new Ellipse2D.Double(cx + 20, cy - 14, 60, 30));
        }
    }

    private void drawHud(Graphics2D g) {
        bar(g, 96, 30, 330, 26, p1.hp, trail1, true, new Color(255, 80, 60), new Color(200, 20, 20));
        bar(g, 534, 30, 330, 26, p2.hp, trail2, false, new Color(90, 190, 255), new Color(30, 90, 220));

        // potret
        g.setColor(Color.BLACK);
        g.fillRoundRect(16, 10, 72, 72, 10, 10);
        g.fillRoundRect(872, 10, 72, 72, 10, 10);
        FighterRenderer.drawPortrait(g, d1, 20, 14, 64, 64);
        FighterRenderer.drawPortrait(g, d2, 876, 14, 64, 64);
        g.setStroke(new BasicStroke(3));
        g.setColor(new Color(225, 45, 45));
        g.drawRoundRect(18, 12, 68, 68, 8, 8);
        g.setColor(new Color(45, 105, 235));
        g.drawRoundRect(874, 12, 68, 68, 8, 8);
        g.setStroke(new BasicStroke(1));

        // nama
        g.setFont(UI.font(20));
        UI.fitOutlineText(g, "1P  " + d1.name, 96, 96, 330, 20, Color.WHITE, Color.BLACK, 2);
        String n2 = adventure ? d2.name : d2.name + (vsCpu ? "  CPU" : "  2P");
        int fs2 = UI.fitSize(g, n2, 20, 330);
        int w2 = g.getFontMetrics(UI.font(fs2)).stringWidth(n2);
        UI.fitOutlineText(g, n2, 864 - w2, 96, 330, 20, Color.WHITE, Color.BLACK, 2);
        energyBar(g, 96, 62, p1, true);
        energyBar(g, 864, 62, p2, false);

        if (adventure) {
            // kemajuan babak: 3 kroco + 1 bos
            for (int i = 0; i < Adventure.FIGHTS_PER_CHAPTER; i++) {
                int cx = 480 + (int) ((i - 1.5) * 26);
                boolean boss = i == Adventure.FIGHTS_PER_CHAPTER - 1;
                Color on = i < step ? new Color(255, 215, 40)
                        : (i == step ? (tick / 15 % 2 == 0 ? Color.WHITE : new Color(255, 215, 40)) : new Color(70, 70, 80));
                g.setColor(Color.BLACK);
                g.fill(new Ellipse2D.Double(cx - 10, 72, 20, 20));
                g.setColor(boss ? new Color(220, 50, 50) : on);
                if (boss && i != step) g.setColor(new Color(120, 40, 44));
                g.fill(new Ellipse2D.Double(cx - 7, 75, 14, 14));
                if (boss) {
                    g.setColor(i == step ? Color.WHITE : new Color(255, 200, 200));
                    g.setFont(UI.font(10));
                    UI.centerText(g, "B", cx, 86);
                }
            }
            g.setFont(UI.font(11));
            g.setColor(new Color(255, 255, 255, 230));
            UI.centerText(g, "CHAPTER " + chapter.label() + "  " + chapter.name, 480, 108);
        } else {
            // penanda ronde yang dimenangkan
            for (int i = 0; i < WIN_TARGET; i++) {
                win(g, 402 - i * 22, 66, i < wins1, new Color(235, 60, 60));
                win(g, 558 + i * 22, 66, i < wins2, new Color(60, 120, 245));
            }
        }

        // timer
        g.setColor(new Color(0, 0, 0, 200));
        g.fillRoundRect(436, 14, 88, 50, 12, 12);
        g.setColor(new Color(255, 215, 40));
        g.setStroke(new BasicStroke(3));
        g.drawRoundRect(436, 14, 88, 50, 12, 12);
        g.setStroke(new BasicStroke(1));
        int secs = Math.max(0, (int) Math.ceil(timeLeft / 60.0));
        g.setFont(UI.font(34));
        UI.outlineCenter(g, String.format("%02d", secs), 480, 52, Color.WHITE, Color.BLACK, 2);
    }

    /** 9 kotak energi biru (3 = skill 1/2, 5 = skill 3, 1 = dash); terisi perlahan seperti loading. */
    private void energyBar(Graphics2D g, int x, int y, Fighter f, boolean left) {
        if (!f.usesEnergy()) return;
        int bw = 22, bh = 10, gap = 3;
        int total = 9 * (bw + gap) - gap;
        int x0 = left ? x : x - total;
        for (int i = 0; i < 9; i++) {
            int bx = x0 + i * (bw + gap);
            g.setColor(new Color(8, 14, 36, 230));
            g.fillRoundRect(bx - 1, y - 1, bw + 2, bh + 2, 4, 4);
            double fill = Math.max(0, Math.min(1, f.energy - i));
            if (fill > 0) {
                int w = (int) Math.round(bw * fill);
                g.setPaint(new GradientPaint(0, y, new Color(130, 215, 255), 0, y + bh, new Color(30, 110, 235)));
                g.fillRoundRect(bx, y, Math.max(2, w), bh, 3, 3);
            }
            g.setColor(new Color(120, 170, 255, 110));
            g.drawRoundRect(bx - 1, y - 1, bw + 1, bh + 1, 4, 4);
        }
    }

    private void win(Graphics2D g, int x, int y, boolean on, Color c) {
        g.setColor(Color.BLACK);
        g.fill(new Ellipse2D.Double(x - 9, y - 9, 18, 18));
        g.setColor(on ? c : new Color(70, 70, 80));
        g.fill(new Ellipse2D.Double(x - 6, y - 6, 12, 12));
    }

    private void bar(Graphics2D g, int x, int y, int w, int h, double hp, double trail, boolean leftSide,
                     Color top, Color bottom) {
        g.setColor(Color.BLACK);
        g.fillRoundRect(x - 4, y - 4, w + 8, h + 8, 10, 10);
        g.setColor(new Color(50, 20, 25));
        g.fillRect(x, y, w, h);
        int tw = (int) (w * trail / 100), hw = (int) (w * hp / 100);
        int tx = leftSide ? x + w - tw : x;   // HP berkurang ke arah luar
        int hx = leftSide ? x + w - hw : x;
        g.setColor(new Color(255, 215, 60));
        g.fillRect(tx, y, tw, h);
        g.setPaint(new GradientPaint(0, y, top, 0, y + h, bottom));
        g.fillRect(hx, y, hw, h);
        g.setColor(new Color(255, 255, 255, 60));
        g.fillRect(hx, y + 2, hw, h / 3);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(x - 4, y - 4, w + 8, h + 8, 10, 10);
        g.setStroke(new BasicStroke(1));
    }

    private void skillBar(Graphics2D g, int x, int y, String name, String key, int cd, int max, Color c) {
        g.setFont(UI.font(11));
        g.setColor(Color.WHITE);
        g.drawString((key.isEmpty() ? "" : "[" + key + "] ") + name.toUpperCase(), x, y - 6);
        g.setColor(new Color(0, 0, 0, 170));
        g.fillRoundRect(x, y, 140, 10, 6, 6);
        double ready = 1.0 - (cd / (double) Math.max(1, max));
        g.setColor(cd == 0 ? new Color(255, 225, 60) : c);
        g.fillRoundRect(x, y, (int) (140 * ready), 10, 6, 6);
    }

    private void drawBanner(Graphics2D g) {
        String t = "", sub = null;
        switch (phase) {
            case INTRO:
                if (adventure) {
                    t = phaseTimer > 60 ? (isBossFight() ? "BOSS FIGHT!" : "FIGHT " + (step + 1) + "/" + Adventure.FIGHTS_PER_CHAPTER)
                            : "FIGHT!";
                    if (phaseTimer > 60) sub = d2.name;
                } else {
                    t = phaseTimer > 60 ? "ROUND " + round : "FIGHT!";
                }
                break;
            case ROUND_END:
                t = (170 - phaseTimer < 80) ? banner
                        : (roundWinner == null ? "" : (roundWinner == p1 ? d1.name : d2.name) + " WINS");
                break;
            case ADV_RESULT:
                return;
            case MATCH_END:
                t = (wins1 > wins2 ? d1.name : d2.name) + " WINS!";
                break;
            default:
                return;
        }
        if (!t.isEmpty()) {
            UI.fitOutlineCenter(g, t, W / 2, 255, W - 80, phase == Phase.INTRO || t.length() < 9 ? 76 : 56,
                    new Color(255, 225, 60), new Color(150, 20, 20), 5);
        }
        if (sub != null) {
            g.setFont(UI.font(18));
            UI.outlineCenter(g, sub, W / 2, 305, Color.WHITE, Color.BLACK, 2);
        }
    }

    /** Latar arena digambar sekali ke BufferedImage lalu dipakai ulang. theme 0 = arena biasa. */
    private BufferedImage makeBackground(int theme) {
        if (theme == 1) return makeAlleyBackground();
        if (theme == 2) return makeHarborBackground();
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, new Color(80, 165, 250), 0, 330, new Color(205, 232, 255)));
        g.fillRect(0, 0, W, 330);
        g.setColor(new Color(255, 250, 200, 210));
        g.fill(new Ellipse2D.Double(730, 55, 80, 80));
        g.setColor(new Color(115, 155, 195));   // gunung
        g.fillPolygon(new Polygon(new int[]{0, 120, 240, 380, 540, 700, 860, 960, 960, 0},
                new int[]{330, 230, 300, 210, 310, 240, 300, 250, 330, 330}, 10));
        Random r = new Random(7);               // kota
        g.setColor(new Color(92, 122, 165));
        for (int x = 0; x < W; x += 40) {
            int h = 30 + r.nextInt(90);
            g.fillRect(x, 330 - h, 34, h);
        }
        g.setPaint(new GradientPaint(0, 330, new Color(195, 135, 75), 0, H, new Color(120, 76, 42)));
        g.fillRect(0, 330, W, H - 330);
        g.setColor(new Color(0, 0, 0, 22));
        for (int y = 352; y < H; y += 22) g.fillRect(0, y, W, 3);
        // pohon di kiri-kanan
        int[] tx = {45, 905, 130, 840};
        for (int x : tx) {
            g.setColor(new Color(90, 60, 35));
            g.fillRect(x - 6, 250, 12, 90);
            g.setColor(new Color(45, 140, 70));
            g.fill(new Ellipse2D.Double(x - 38, 185, 76, 76));
            g.setColor(new Color(60, 165, 85));
            g.fill(new Ellipse2D.Double(x - 26, 195, 40, 40));
        }
        // rumput tepi bawah
        g.setColor(new Color(50, 150, 60));
        for (int x = 0; x < W; x += 14) {
            int h = 14 + r.nextInt(16);
            g.fillPolygon(new Polygon(new int[]{x, x + 7, x + 14}, new int[]{H, H - h, H}, 3));
        }
        g.dispose();
        return img;
    }

    /** Peta 1: gang sempit kota di senja hari (dinding bata, jendela menyala, jalan berbatu). */
    private BufferedImage makeAlleyBackground() {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        Random r = new Random(11);
        g.setPaint(new GradientPaint(0, 0, new Color(58, 44, 96), 0, 300, new Color(238, 142, 108)));
        g.fillRect(0, 0, W, 330);
        g.setColor(new Color(255, 214, 150, 200));                 // matahari terbenam
        g.fill(new Ellipse2D.Double(680, 150, 110, 110));
        // gedung jauh
        g.setColor(new Color(70, 52, 96));
        for (int x = -10; x < W; x += 58) {
            int h = 70 + r.nextInt(120);
            g.fillRect(x, 300 - h, 52, h + 40);
        }
        g.setColor(new Color(255, 220, 130, 200));                 // jendela menyala
        for (int x = 4; x < W; x += 58) for (int y = 140; y < 290; y += 22) if (r.nextInt(5) == 0) g.fillRect(x + r.nextInt(30), y, 6, 8);
        // dinding bata dekat
        g.setColor(new Color(112, 62, 56));
        g.fillRect(0, 232, W, 108);
        g.setColor(new Color(92, 48, 44));
        for (int y = 232, row = 0; y < 340; y += 12, row++) {
            g.fillRect(0, y, W, 2);
            for (int x = (row % 2) * 22; x < W; x += 44) g.fillRect(x, y, 2, 12);
        }
        g.setColor(new Color(0, 0, 0, 70));
        g.fillRect(0, 232, W, 8);
        // pipa & jendela kayu
        g.setColor(new Color(70, 76, 86));
        g.fillRect(150, 232, 14, 108);
        g.fillRect(790, 232, 14, 108);
        g.setColor(new Color(46, 40, 52));
        g.fillRect(400, 262, 70, 52);
        g.setColor(new Color(236, 190, 110));
        g.fillRect(406, 268, 26, 40);
        g.fillRect(438, 268, 26, 40);
        // jalan berbatu
        g.setPaint(new GradientPaint(0, 340, new Color(96, 90, 100), 0, H, new Color(52, 48, 58)));
        g.fillRect(0, 340, W, H - 340);
        g.setColor(new Color(0, 0, 0, 50));
        for (int y = 352; y < H; y += 22) {
            g.fillRect(0, y, W, 2);
            for (int x = ((y / 22) % 2) * 30; x < W; x += 60) g.fillRect(x, y, 2, 22);
        }
        // tong sampah di tepi
        for (int x : new int[]{40, 880}) {
            g.setColor(new Color(60, 70, 66));
            g.fillRoundRect(x, 400, 50, 64, 8, 8);
            g.setColor(new Color(90, 100, 94));
            g.fillRect(x, 400, 50, 6);
            g.setColor(new Color(40, 48, 44));
            g.fillRect(x + 10, 412, 4, 46);
            g.fillRect(x + 24, 412, 4, 46);
            g.fillRect(x + 38, 412, 4, 46);
        }
        g.dispose();
        return img;
    }

    /** Peta 2: dermaga pelabuhan malam hari (bulan, laut, derek, papan kayu). */
    private BufferedImage makeHarborBackground() {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        Random r = new Random(23);
        g.setPaint(new GradientPaint(0, 0, new Color(10, 14, 38), 0, 280, new Color(42, 64, 116)));
        g.fillRect(0, 0, W, 330);
        g.setColor(new Color(255, 255, 255, 200));                 // bintang
        for (int i = 0; i < 70; i++) g.fillRect(r.nextInt(W), r.nextInt(200), 2, 2);
        g.setColor(new Color(250, 246, 214));                      // bulan
        g.fill(new Ellipse2D.Double(120, 50, 70, 70));
        g.setColor(new Color(40, 64, 110));
        g.fill(new Ellipse2D.Double(138, 44, 62, 62));
        // laut
        g.setPaint(new GradientPaint(0, 250, new Color(22, 48, 92), 0, 340, new Color(12, 26, 56)));
        g.fillRect(0, 250, W, 90);
        g.setColor(new Color(250, 246, 214, 90));
        for (int y = 258; y < 336; y += 9) g.fillRect(100 + r.nextInt(70), y, 18 + r.nextInt(26), 2);
        // derek pelabuhan
        g.setColor(new Color(18, 22, 40));
        g.fillRect(610, 120, 10, 160);
        g.fillRect(740, 120, 10, 160);
        g.fillRect(600, 112, 170, 10);
        g.fillRect(770, 118, 90, 6);
        g.setStroke(new BasicStroke(3));
        g.drawLine(615, 120, 680, 280);
        g.drawLine(745, 120, 680, 280);
        g.setStroke(new BasicStroke(1));
        // mercusuar
        g.setColor(new Color(204, 204, 214));
        g.fillPolygon(new Polygon(new int[]{850, 892, 884, 858}, new int[]{270, 270, 170, 170}, 4));
        g.setColor(new Color(190, 50, 50));
        g.fillRect(856, 200, 34, 18);
        g.fillRect(852, 240, 40, 18);
        g.setColor(new Color(255, 236, 140));
        g.fillRect(862, 150, 22, 20);
        g.setColor(new Color(255, 236, 140, 50));
        g.fillPolygon(new Polygon(new int[]{862, 0, 0}, new int[]{158, 110, 210}, 3));
        // dermaga kayu
        g.setPaint(new GradientPaint(0, 340, new Color(132, 92, 58), 0, H, new Color(78, 52, 34)));
        g.fillRect(0, 340, W, H - 340);
        g.setColor(new Color(0, 0, 0, 60));
        g.fillRect(0, 340, W, 5);
        for (int y = 366; y < H; y += 26) g.fillRect(0, y, W, 2);
        for (int y = 345, row = 0; y < H; y += 26, row++) for (int x = (row % 2) * 70; x < W; x += 140) g.fillRect(x, y, 2, 26);
        // tonggak tambat & peti
        for (int x : new int[]{46, 892}) {
            g.setColor(new Color(36, 36, 44));
            g.fillRoundRect(x, 414, 26, 46, 8, 8);
            g.fillRect(x - 6, 410, 38, 8);
        }
        g.setColor(new Color(150, 108, 64));
        g.fillRect(96, 420, 44, 44);
        g.setColor(new Color(100, 68, 38));
        g.drawRect(96, 420, 44, 44);
        g.drawLine(96, 420, 140, 464);
        g.drawLine(140, 420, 96, 464);
        g.dispose();
        return img;
        
        
    }
}
