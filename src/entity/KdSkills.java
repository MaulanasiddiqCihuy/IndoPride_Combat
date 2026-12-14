package entity;

import java.util.List;

/** Logika 3 skill KANG DM: Laser HP, Barak Tentara, Hujan Cangcut. */
// ATRIBUSI AI (Claude): diubah menjadi strategi SkillSet dengan bantuan AI.
final class KdSkills implements SkillSet {
    @Override
    public int[] cooldowns() {
        return new int[]{170, 320, 430};
    }

    @Override
    public int duration(Fighter f, int n) {
        return n == 1 ? 96 : n == 2 ? 110 : 150;
    }

    @Override
    public String soundName(int n) {
        return "kd_skill" + n;
    }

    @Override
    public void skill1(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        f.vx = 0;
        if (e == 48) shots.add(new KdLaser(f, dir, f.skill1Damage()));
    }

    @Override
    public void skill2(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        f.vx = 0;
        if (e == 18) shots.add(new KdBarracks(f, opp, f.skill2Damage()));
    }

    @Override
    public void skill3(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        f.vx = 0;
        if (e == 34) shots.add(new KdUnderwear(f, opp));
    }
}
