package entity;

import java.util.Map;
import model.CharacterData;

// ATRIBUSI AI (Claude): kelas pemilih strategi skill dibuat dengan bantuan AI.
/** Memilih {@link SkillSet} untuk satu karakter. */
final class SkillSets {
    private static final SkillSet BASIC = new BasicSkills();
    private static final SkillSet GUFRON = new GufronSkills();
    private static final Map<String, SkillSet> BY_ID = Map.of(
            "dr", new DrSkills(), "kd", new KdSkills(), "par", new ParSkills(),
            "fuf", new FufSkills(), "mul", new MulSkills(), "meg", new MegSkills());

    private SkillSets() {
    }

    static SkillSet of(CharacterData d) {
        return d.custom ? GUFRON : BY_ID.getOrDefault(d.skillSet, BASIC);
    }
}
