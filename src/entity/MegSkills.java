package entity;

import java.util.List;

/** Logika 3 skill MEGACHAN: Banteng Seruduk, Pulau Jatuh, Teriak Rakyat. */
// ATRIBUSI AI (Claude): diubah menjadi strategi SkillSet dengan bantuan AI.
final class MegSkills implements SkillSet {
    @Override
    public int[] cooldowns() {
        return new int[]{240, 300, 380};
    }

    @Override
    public int duration(Fighter f, int n) {
        return n == 1 ? 190 : n == 2 ? 130 : 150;
    }

    @Override
    public String soundName(int n) {
        return "meg_skill" + n;
    }

    @Override
    public void skill1(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        f.vx = 0;
        if (e == 24) shots.add(new MegBull(f, opp));
    }

    @Override
    public void skill2(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        f.vx = 0;
        if (e == 14) shots.add(new MegIsland(f, opp));
    }

    @Override
    public void skill3(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        f.vx = 0;
        if (e == 30) shots.add(new MegTextLaser(f, dir, f.skill1Damage()));
    }
}
