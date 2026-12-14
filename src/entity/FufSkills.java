package entity;

import java.util.List;

/** Logika 3 skill FUF4F4: Cairan Asam, Hakim Palu, Pengejar Musuh. */
// ATRIBUSI AI (Claude): diubah menjadi strategi SkillSet dengan bantuan AI.
final class FufSkills implements SkillSet {
    @Override
    public int[] cooldowns() {
        return new int[]{230, 330, 480};
    }

    @Override
    public int duration(Fighter f, int n) {
        return n == 1 ? 125 : n == 2 ? 110 : 140;
    }

    @Override
    public String soundName(int n) {
        return "fuf_skill" + n;
    }

    @Override
    public void skill1(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        f.vx = 0;
        if (e == 58) shots.add(new FufAcid(f, dir, f.skill1Damage()));
    }

    @Override
    public void skill2(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        f.vx = 0;
        if (e == 20) shots.add(new FufHakim(f, opp, f.skill2Damage()));
    }

    @Override
    public void skill3(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        f.vx = 0;
        if (e == 44) shots.add(new FufChasers(f, opp));
    }
}
