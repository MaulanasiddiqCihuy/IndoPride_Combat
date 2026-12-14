package entity;

import java.util.List;

/** Logika 3 skill DR T1RT4 (dipanggil dari Fighter.runAction tiap frame). */
// ATRIBUSI AI (Claude): diubah menjadi strategi SkillSet dengan bantuan AI.
final class DrSkills implements SkillSet {
    @Override
    public int[] cooldowns() {
        return new int[]{180, 260, 700};
    }

    @Override
    public int duration(Fighter f, int n) {
        boolean g = f.giantTime > 0;
        return n == 1 ? (g ? 56 : 64) : n == 2 ? (g ? 90 : 70) : 84;
    }

    @Override
    public String soundName(int n) {
        return "dr_skill" + n;
    }

    @Override
    public boolean hasGiantForm() {
        return true;
    }

    /** Skill 1 - Hantaman Raksasa: dua tangan menghantam; tanah retak menjalar & membuat musuh STUN. */
    @Override
    public void skill1(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        boolean g = f.giantTime > 0;
        int impact = g ? 36 : 40;
        if (e < impact) f.vx *= 0.5;
        if (e == impact) {
            boolean hit = f.tryHit(opp, 100, f.skill1Damage() * (g ? 1.7 : 1.6), -130, 0, 12, 22);   // kena langsung
            if (g && hit) opp.launch();
            shots.add(new FistCrack(f, dir, g));
        }
    }

    /** Skill 2 - Semburan Cairan (versi raksasa: lebih besar, lebih banyak, lebih sakit). */
    @Override
    public void skill2(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        boolean g = f.giantTime > 0;
        int fire = g ? 42 : 24;                                // fase 3: saat frame g_s2_6 muncul
        if (e == fire) shots.add(new LiquidBeam(f, dir, g, f.skill2Damage() * (g ? 1.7 : 1.3)));
    }

    /** Skill 3 - Push up lalu berubah jadi raksasa (3x lipat) selama 7 detik. */
    @Override
    public void skill3(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        f.vx = 0;
        if (e == 63) {
            f.tryHit(opp, 120, 12, -150, 0, 16, 28);           // ledakan perubahan
            f.giantTime = 420;                                 // 7 detik (60 fps)
            f.giantIntro = 16;
            f.actionFrames = 0;                                // animasi selesai -> mode raksasa
            f.sk3Cd = f.sk3CdMax + 420;                        // cooldown dihitung setelah mode raksasa
            shots.add(new GiantBurst(f));
        }
    }
}
