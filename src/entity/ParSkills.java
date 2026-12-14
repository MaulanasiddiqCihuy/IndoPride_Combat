package entity;

import java.util.List;

/** Logika 3 skill PARORO: Pohon Sawit, Teriakan Gelombang, Mobil MBG. */
// ATRIBUSI AI (Claude): diubah menjadi strategi SkillSet dengan bantuan AI.
final class ParSkills implements SkillSet {
    @Override
    public int[] cooldowns() {
        return new int[]{260, 300, 520};
    }

    @Override
    public int duration(Fighter f, int n) {
        return n == 1 ? 90 : n == 2 ? 120 : 100;
    }

    @Override
    public String soundName(int n) {
        return "par_skill" + n;
    }

    @Override
    public void skill1(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        f.vx = 0;
        if (e == 22) shots.add(new ParTree(f, opp, f.skill1Damage()));
    }

    @Override
    public void skill2(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        f.vx = 0;
        if (e == 52) shots.add(new ParWave(f, dir, f.skill2Damage()));
    }

    @Override
    public void skill3(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        f.vx = 0;
        if (e == 26) shots.add(new ParCar(f, opp, f.skill1Damage()));
    }
}
