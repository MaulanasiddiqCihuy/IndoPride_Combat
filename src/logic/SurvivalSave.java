package logic;

import exception.SaveException;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.Properties;

/**
 * Simpan dan lanjutkan mode Bertahan memakai berkas. Satu simpanan per akun.
 *
 * <p>ATRIBUSI AI (Claude): kelas ini dibuat dengan bantuan AI.</p>
 */
public final class SurvivalSave {
    public String hero = "";
    public int round = 1, kills, points, frames, damagePicks, healthPicks, shieldPicks;
    public double hp = 100;
    public boolean choosingUpgrade;

    /** Lokasi berkas simpanan milik satu akun. */
    public static File fileFor(String user) {
        return new File(System.getProperty("user.home"), ".stickfighter/survival_" + user + ".properties");
    }

    /** Menulis simpanan ke berkas. */
    public void write(File file) throws SaveException {
        Properties p = new Properties();
        p.setProperty("hero", hero);
        p.setProperty("round", String.valueOf(round));
        p.setProperty("kills", String.valueOf(kills));
        p.setProperty("points", String.valueOf(points));
        p.setProperty("frames", String.valueOf(frames));
        p.setProperty("damagePicks", String.valueOf(damagePicks));
        p.setProperty("healthPicks", String.valueOf(healthPicks));
        p.setProperty("shieldPicks", String.valueOf(shieldPicks));
        p.setProperty("hp", String.valueOf(hp));
        p.setProperty("choosingUpgrade", String.valueOf(choosingUpgrade));
        try {
            Files.createDirectories(file.getAbsoluteFile().getParentFile().toPath());
            try (OutputStream out = Files.newOutputStream(file.toPath())) {
                p.store(out, "Indopride Combat - mode Bertahan");
            }
        } catch (IOException e) {
            throw new SaveException("GAGAL MENYIMPAN PERMAINAN", e);
        }
    }

    /** Membaca simpanan; berkas rusak atau tidak lengkap menghasilkan SaveException. */
    public static SurvivalSave read(File file) throws SaveException {
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file.toPath())) {
            p.load(in);
            SurvivalSave s = new SurvivalSave();
            s.hero = p.getProperty("hero", "");
            s.round = number(p, "round", 1);
            s.kills = number(p, "kills", 0);
            s.points = number(p, "points", 0);
            s.frames = number(p, "frames", 0);
            s.damagePicks = number(p, "damagePicks", 0);
            s.healthPicks = number(p, "healthPicks", 0);
            s.shieldPicks = number(p, "shieldPicks", 0);
            s.hp = Double.parseDouble(p.getProperty("hp", ""));
            s.choosingUpgrade = Boolean.parseBoolean(p.getProperty("choosingUpgrade"));
            if (s.hero.isEmpty() || !(s.hp > 0)) throw new IllegalArgumentException("isi simpanan tidak sah");
            return s;
        } catch (IOException | IllegalArgumentException e) {
            throw new SaveException("BERKAS SIMPANAN RUSAK ATAU TIDAK BISA DIBACA", e);
        }
    }

    private static int number(Properties p, String key, int min) {
        int v = Integer.parseInt(p.getProperty(key, ""));
        if (v < min) throw new IllegalArgumentException(key + " di bawah batas");
        return v;
    }
}
