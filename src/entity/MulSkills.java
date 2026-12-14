package entity;

import java.util.List;

/** Logika 3 skill MULYONO: Hujan Jalan Tol, Makan Nasi, Podium Rakyat. */
// ATRIBUSI AI (Claude): diubah menjadi strategi SkillSet dengan bantuan AI.
final class MulSkills implements SkillSet {
    @Override
    public int[] cooldowns() {
        return new int[]{300, 420, 1500};
    }

    @Override
    public int duration(Fighter f, int n) {
        return n == 1 ? 150 : n == 2 ? 170 : 1084;
    }

    @Override
    public String soundName(int n) {
        return "mul_skill" + n;
    }

    /** Skill 1 - terbang, pusaran black hole menjatuhkan 4 potongan jalan tol. */
    @Override
    public void skill1(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        f.vx = 0;
        if (e == 1) shots.add(new MulRoadRain(f, opp));
    }

    /** Skill 2 - makan nasi: darah +40 (boleh melewati 100), pengisian skill dipercepat. */
    @Override
    public void skill2(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        f.vx = 0;
        if (e == 66 || e == 79 || e == 92 || e == 108) {
            f.heal(10);
            shots.add(new HealFx(f));
        }
        if (e == 66) f.cdBoost = 1200;          // 20 detik pengisian skill ~3x lebih cepat
    }

    /** Skill 3 - podium: lawan di-stun selama pidato, lalu penduduk berlari menabrak lawan. */
    static final int SPEECH_END = 1010;

    @Override
    public void skill3(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir) {
        f.vx = 0;
        if (e >= 8 && e < SPEECH_END) {                      // selama pidato: SEMUA musuh kena CC keras (kaget + stun), tanpa slow
            for (Fighter t : f.targets(opp)) {
                if (t.isDead() || t.state == Fighter.State.DEFEAT) continue;
                t.slowTime = 0;                              // pastikan tidak ada efek slow sama sekali
                t.downFx = 0;
                t.stun(14, true);                            // diulang tiap frame = terkunci penuh, skill/serangan musuh terputus
                if (t.state == Fighter.State.HIT) {          // (musuh mode raksasa tetap kebal stun)
                    if (e == 8) t.vy = -7;                   // kaget: terlompat sedikit
                    t.surpriseFx = 14;
                    if (e % 30 == 0) t.chip(0.7);
                }
            }
        }
        if (e == SPEECH_END) shots.add(new MulCrowd(f, opp));
    }
}
