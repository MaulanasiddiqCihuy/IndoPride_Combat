package entity;

import java.util.List;

/** Logika 3 skill Mamang Gufron (dipanggil dari Fighter.runAction tiap frame). */
// ATRIBUSI AI (Claude): diubah menjadi strategi SkillSet dengan bantuan AI.
final class GufronSkills implements SkillSet {
    @Override
    public int[] cooldowns() {
        return new int[]{200, 340, 420};
    }

    @Override
    public int duration(Fighter f, int n) {
        return n == 1 ? 56 : n == 2 ? 112 : 100;
    }

    /** Frame (e) saat tongkat menghentak tanah di animasi skill 1 (frame ke-10 dari 20). */
    static final int S1_IMPACT = 25;
    /** Frame (e) saat babi hutan muncul dari asap di animasi skill 3. */
    static final int S3_SPAWN = 56;

    /** Skill 1 - Semut Raksasa: hentak tongkat ke tanah, semut keluar dari cahaya. */
    @Override
    public void skill1(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        if (e == S1_IMPACT) shots.add(new AntSwarm(f, dir, 12 + f.data.technique * 2.0));
    }

    /** Skill 2 - Laser Bidadari: tongkat berapi, 4 bidadari pengecoh, tembakan laser. */
    @Override
    public void skill2(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        if (e == 26) shots.add(new AngelLaser(f, dir, f.skill2Damage() * 1.25));
    }

    /** Skill 3 - Babi Hutan: Gufron mengumpulkan tenaga, asap muncul, babi hutan keluar dan menubruk musuh. */
    @Override
    public void skill3(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        f.vx *= 0.5;
        if (e == S3_SPAWN) {
            double dist = Math.abs(opp.x - f.x);
            double off = Math.max(110, Math.min(212, dist - 50));
            shots.add(new BoarCharge(f, f.x + dir * off, dir, 14 + f.data.power * 1.7));
        }
    }
}
