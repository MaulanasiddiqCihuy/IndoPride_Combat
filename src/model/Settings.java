package model;

import util.AppLog;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Properties;

/** Pengaturan global: kesulitan AI, volume, bahasa, dan tombol. Disimpan di folder home pemain. */
public class Settings {
    public static final String[] AI_NAMES = {"EASY", "NORMAL", "HARD", "EXPERT"};
    public static int aiLevel = 1;      // 0 = mudah, 1 = sedang, 2 = sulit, 3 = ahli
    public static int musicVol = 7;     // 0..10
    public static int sfxVol = 8;       // 0..10
    public static int voiceVol = 8;     // 0..10 (suara skill)
    public static int lang = 0;         // 0 = Indonesia, 1 = English
    public static boolean smooth = true;   // gerakan halus (akselerasi / perlambatan)
    public static boolean analog = false;  // kontrol analog di layar (stick + tombol, dipakai dengan mouse/layar sentuh)

    private static final File FILE = new File(System.getProperty("user.home"), ".stickfighter_settings.properties");

    private Settings() {
    }

    /** Membaca pengaturan dari file (jika ada). Aman dipanggil kapan saja. */
    public static void load() {
        Properties p = new Properties();
        if (FILE.isFile()) {
            try (FileInputStream in = new FileInputStream(FILE)) {
                p.load(in);
            } catch (Exception e) {
                AppLog.warn("Gagal membaca pengaturan, memakai nilai bawaan", e);
            }
        }
        aiLevel = num(p, "aiLevel", aiLevel, 0, 3);
        musicVol = num(p, "musicVol", musicVol, 0, 10);
        sfxVol = num(p, "sfxVol", sfxVol, 0, 10);
        voiceVol = num(p, "voiceVol", voiceVol, 0, 10);
        lang = num(p, "lang", lang, 0, 1);
        smooth = num(p, "smooth", smooth ? 1 : 0, 0, 1) == 1;
        analog = num(p, "analog", analog ? 1 : 0, 0, 1) == 1;
        Keymap.load(p);
        apply();
    }

    /** Menyimpan pengaturan ke file. */
    public static void save() {
        Properties p = new Properties();
        p.setProperty("aiLevel", String.valueOf(aiLevel));
        p.setProperty("musicVol", String.valueOf(musicVol));
        p.setProperty("sfxVol", String.valueOf(sfxVol));
        p.setProperty("voiceVol", String.valueOf(voiceVol));
        p.setProperty("lang", String.valueOf(lang));
        p.setProperty("smooth", smooth ? "1" : "0");
        p.setProperty("analog", analog ? "1" : "0");
        Keymap.store(p);
        try (FileOutputStream out = new FileOutputStream(FILE)) {
            p.store(out, "Indopride Combat settings");
        } catch (Exception e) {
            AppLog.warn("Gagal menyimpan pengaturan", e);
        }
    }

    /** Menerapkan volume ke mesin suara (musik langsung berubah). */
    public static void apply() {
        assets.Sfx.refreshVolume();
    }

    private static int num(Properties p, String k, int def, int lo, int hi) {
        try {
            return Math.max(lo, Math.min(hi, Integer.parseInt(p.getProperty(k, String.valueOf(def)).trim())));
        } catch (Exception e) {
            return def;
        }
    }
}
