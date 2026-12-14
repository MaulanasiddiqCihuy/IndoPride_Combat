package entity;

import java.util.List;

/**
 * DESIGN PATTERN: Strategy untuk kemampuan tiap karakter.
 *
 * <p>Alasan (3 kalimat): Tiap karakter punya cooldown, durasi, suara, dan efek skill yang berbeda.
 * Sebelumnya perbedaan itu ditulis sebagai rantai if-else di {@link Fighter}. Dengan interface ini,
 * Fighter cukup memanggil strategi miliknya tanpa memeriksa siapa karakternya.</p>
 *
 * <p>Dua kemungkinan nyata: (1) karakter baru ditambahkan cukup dengan satu kelas baru dan satu baris
 * di {@link SkillSets}; (2) angka keseimbangan satu karakter diubah tanpa menyentuh karakter lain.</p>
 *
 * <p>ATRIBUSI AI (Claude): interface ini dan pemindahan logika dari Fighter dibuat dengan bantuan AI.</p>
 */
interface SkillSet {
    /** Cooldown dasar skill 1, 2, 3 (frame), sebelum dipengaruhi Technique. */
    int[] cooldowns();

    /** Lama animasi skill ke-n (frame). */
    int duration(Fighter f, int n);

    default String soundName(int n) {
        return "skill" + n;
    }

    /** True bila skill 1 dan 2 punya suara pengeluaran. */
    default boolean hasVoice() {
        return true;
    }

    /** True bila karakter punya wujud raksasa (kebal CC ringan, tendangan khusus, dash tabrak). */
    default boolean hasGiantForm() {
        return false;
    }

    void skill1(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir);

    void skill2(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir);

    void skill3(Fighter f, Fighter opp, List<Projectile> shots, int e, int dir);
}
