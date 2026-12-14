package model;

import logic.LevelSystem;
import util.AppLog;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

/**
 * Kemajuan mode Petualangan: babak yang sudah selesai dan karakter yang sudah dibuka.
 * Disimpan otomatis di  ~/.stickfighter/progress.properties
 */
public class Progress {
    private static final Set<String> cleared = new HashSet<>();
    private static final Set<String> unlocked = new HashSet<>();
    private static int exp = 0;                 // total EXP (bertambah hanya dari mode Petualangan)
    private static String heroId = "";          // karakter yang sedang digunakan ("" = belum memilih)
    private static File FILE = fileFor(null);
    /** Akun developer: semua karakter & babak terbuka, dan progres tidak disimpan. */
    private static boolean devMode = false;

    static {
        load();
    }

    private static File fileFor(String user) {
        String name = (user == null || user.isEmpty()) ? "progress.properties" : "progress_" + user + ".properties";
        return new File(System.getProperty("user.home"), ".stickfighter/" + name);
    }

    /** Ganti akun aktif: progres tiap akun disimpan di file sendiri. */
    public static void setUser(String user, boolean developer) {
        devMode = developer;
        cleared.clear();
        unlocked.clear();
        exp = 0;
        heroId = "";
        FILE = fileFor(user);
        load();
    }

    private static void defaults() {
        unlocked.add("mamang_gufron");   // karakter awal; karakter lain didapat dari babak petualangan
    }

    // ATRIBUSI AI (Claude): bagian EXP/level dan karakter yang digunakan (equip) dibuat dengan bantuan AI.
    // ------------------------------------------------------------------ EXP & level
    /** EXP yang dibutuhkan untuk naik dari level L ke level L+1 (rumus ada di {@link LevelSystem}). */
    public static int expToNext(int level) {
        return LevelSystem.expToNext(level);
    }

    public static int totalExp() {
        return exp;
    }

    public static int level() {
        return LevelSystem.levelFor(exp);
    }

    /** EXP yang sudah terkumpul di level sekarang. */
    public static int expInLevel() {
        return LevelSystem.expInLevel(exp);
    }

    /** Menambah EXP (hanya dipanggil dari mode Petualangan). Mengembalikan level baru. */
    public static int addExp(int amount) {
        if (amount <= 0) return level();
        exp += amount;
        save();
        return level();
    }

    // ------------------------------------------------------------------ karakter yang digunakan
    /** Karakter yang sedang digunakan, atau null bila belum memilih / karakternya belum dimiliki. */
    public static CharacterData equippedHero() {
        if (heroId.isEmpty()) return null;
        for (CharacterData d : CharacterData.roster()) if (d.id().equals(heroId) && isUnlocked(d)) return d;
        return null;
    }

    public static boolean isEquipped(CharacterData d) {
        CharacterData e = equippedHero();
        return e != null && e.id().equals(d.id());
    }

    /** Menggunakan karakter (harus sudah dimiliki). */
    public static boolean equip(CharacterData d) {
        if (!isUnlocked(d)) return false;
        heroId = d.id();
        save();
        return true;
    }

    // ------------------------------------------------------------------ karakter
    public static boolean isUnlocked(CharacterData d) {
        if (devMode) return true;
        return unlocked.contains(d.id());
    }

    public static int unlockedCount() {
        return devMode ? CharacterData.roster().size() : unlocked.size();
    }

    public static boolean unlock(String id) {
        boolean added = unlocked.add(id);
        if (added) save();
        return added;
    }

    public static void unlockAll() {
        if (devMode) return;
        for (CharacterData d : CharacterData.roster()) unlocked.add(d.id());
        save();
    }

    // ------------------------------------------------------------------ babak
    public static boolean isCleared(Adventure.Chapter c) {
        return cleared.contains(c.id());   // developer: tetap menurut hasil main (hanya akses yang dibuka semua)
    }

    public static int clearedCount(Adventure.MapDef m) {
        int n = 0;
        for (Adventure.Chapter c : m.chapters) if (isCleared(c)) n++;
        return n;
    }

    public static boolean isMapOpen(int mapIndex) {
        List<Adventure.MapDef> maps = Adventure.maps();
        if (mapIndex < 0 || mapIndex >= maps.size() || maps.get(mapIndex).comingSoon) return false;
        if (devMode) return true;
        if (mapIndex == 0) return true;
        Adventure.MapDef prev = maps.get(mapIndex - 1);
        return clearedCount(prev) >= prev.chapters.size();
    }

    /** Babak bisa dimainkan jika petanya terbuka dan babak sebelumnya di peta itu sudah selesai. */
    public static boolean isAvailable(Adventure.Chapter c) {
        if (!isMapOpen(c.map)) return false;
        if (devMode) return true;
        if (c.index == 0) return true;
        Adventure.MapDef m = Adventure.maps().get(c.map);
        return isCleared(m.chapters.get(c.index - 1));
    }

    /** Dipanggil saat babak selesai. Mengembalikan id karakter baru (atau null). */
    public static String complete(Adventure.Chapter c) {
        if (devMode) return null;   // developer sudah punya semuanya; tidak perlu menyimpan
        cleared.add(c.id());
        String reward = null;
        if (c.rewardId != null && unlocked.add(c.rewardId)) reward = c.rewardId;
        save();
        return reward;
    }

    public static void reset() {
        if (devMode) return;
        cleared.clear();
        unlocked.clear();
        exp = 0;
        heroId = "";
        defaults();
        save();
    }

    // ------------------------------------------------------------------ simpan / muat
    private static void load() {
        defaults();
        if (!FILE.isFile()) return;
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(FILE)) {
            p.load(in);
        } catch (IOException e) {
            return;
        }
        fill(cleared, p.getProperty("cleared", ""));
        fill(unlocked, p.getProperty("unlocked", ""));
        try {
            exp = Math.max(0, Integer.parseInt(p.getProperty("exp", "0").trim()));
        } catch (NumberFormatException e) {
            exp = 0;
        }
        heroId = p.getProperty("hero", "").trim();
        defaults();
    }

    private static void fill(Set<String> set, String csv) {
        for (String s : csv.split(",")) if (!s.trim().isEmpty()) set.add(s.trim());
    }

    private static void save() {
        if (FILE == null || FILE.getName().equals("progress.properties")) return;   // belum ada akun yang masuk
        Properties p = new Properties();
        p.setProperty("cleared", String.join(",", cleared));
        p.setProperty("unlocked", String.join(",", unlocked));
        p.setProperty("exp", String.valueOf(exp));
        p.setProperty("hero", heroId);
        try {
            File dir = FILE.getParentFile();
            if (!dir.isDirectory()) dir.mkdirs();
            try (OutputStream out = new FileOutputStream(FILE)) {
                p.store(out, "Indopride Combat adventure progress");
            }
        } catch (IOException | SecurityException e) {
            AppLog.warn("Gagal menyimpan progres Petualangan (game tetap berjalan)", e);
        }
    }
}
