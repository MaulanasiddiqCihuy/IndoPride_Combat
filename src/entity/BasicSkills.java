package entity;

import java.util.List;

// ATRIBUSI AI (Claude): logika skill dasar dipindah dari Fighter dengan bantuan AI.
/** Skill karakter tanpa kemampuan khusus (termasuk tikus): bola energi dan terjangan. */
final class BasicSkills implements SkillSet {
    @Override
    public int[] cooldowns() {
        return new int[]{150, 240, 0};
    }

    @Override
    public int duration(Fighter f, int n) {
        return n == 1 ? 28 : 30;
    }

    @Override
    public boolean hasVoice() {
        return false;
    }

    @Override
    public void skill1(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        if (e == 10) shots.add(new EnergyBall(f.x + dir * 32, f.y - 62, dir * 9.5, f.skill1Damage(), f));
    }

    @Override
    public void skill2(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        if (e >= 4 && e <= 18) {
            f.vx = dir * 11;
            if (!f.actionHitDone && f.tryHit(opp, f.data.reach + 2, f.skill2Damage(), -100, -10, 14, 24)) {
                f.actionHitDone = true;
                f.vx = 0;
            }
        } else {
            f.vx *= 0.6;
        }
    }

    @Override
    public void skill3(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        // tidak punya skill ketiga
    }
}
