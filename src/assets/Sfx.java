package assets;

import util.AppLog;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;

/**
 * Suara game. File WAV ada di src/assets/sounds/ :
 *   skill1.wav, skill2.wav, skill3.wav  = suara PENGELUARAN SKILL Mamang Gufron
 *   swing.wav (ayunan tongkat), hit.wav (pukulan kena), block.wav (tangkisan)
 *   music_battle.wav                    = musik latar pertarungan (loop)
 *   music_login.wav, music_loading.wav  = musik layar login dan loading
 *   music_lobby.wav                     = musik lobi / layar menu (loop)
 *   loading_done.wav                    = bunyi saat loading selesai
 * Semua error audio diabaikan agar game tetap jalan di komputer tanpa speaker.
 * Tekan F9 saat bertarung untuk mute / unmute.
 */
public class Sfx {
    private static final Map<String, byte[]> cache = new HashMap<>();
    private static final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "sfx");
        t.setDaemon(true);
        return t;
    });
    private static Clip music;
    private static String wantTrack;      // musik latar yang diminta (null = diam)
    private static String playingTrack;
    public static boolean muted;
    /** Suara skill yang sedang diputar, per pemilik (Fighter) - agar bisa dihentikan saat skill batal. */
    private static final Map<Object, Clip> voices = new ConcurrentHashMap<>();

    /** Volume 0..10 -> desibel (0 = hening). */
    private static float volDb(int v) {
        if (v <= 0) return -80f;
        return (float) (20 * Math.log10(Math.min(10, v) / 10.0));
    }

    /** Dipanggil saat volume di Settings berubah: musik ikut berubah langsung. */
    public static void refreshVolume() {
        worker.execute(() -> {
            if (music != null) gain(music, -9f + volDb(model.Settings.musicVol));
        });
    }

    private static byte[] load(String name) {
        byte[] b = cache.get(name);
        if (b != null) return b;
        try (InputStream in = Sfx.class.getResourceAsStream("/assets/sounds/" + name + ".wav")) {
            if (in == null) return null;
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            in.transferTo(bo);
            b = bo.toByteArray();
            cache.put(name, b);
            return b;
        } catch (Exception e) {
            return null;
        }
    }

    private static void gain(Clip c, float db) {
        try {
            if (c.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl fc = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
                fc.setValue(Math.max(fc.getMinimum(), Math.min(fc.getMaximum(), db)));
            }
        } catch (Exception e) {
            AppLog.fine("Gagal mengatur volume suara", e);
        }
    }

    public static void play(String name) {
        play(name, 0f);
    }

    public static void play(String name, float db) {
        if (muted) return;
        worker.execute(() -> {
            try {
                byte[] b = load(name);
                if (b == null) return;
                AudioInputStream ais = AudioSystem.getAudioInputStream(new ByteArrayInputStream(b));
                Clip c = AudioSystem.getClip();
                c.open(ais);
                gain(c, db + volDb(model.Settings.sfxVol));
                c.addLineListener(ev -> {
                    if (ev.getType() == LineEvent.Type.STOP) c.close();
                });
                c.start();
            } catch (Throwable e) {
                AppLog.fine("Gagal memutar efek suara", e);
            }
        });
    }

    /** Menyalakan / mematikan musik pertarungan (loop). */
    public static void music(boolean on) {
        track(on ? "music_battle" : null);
    }

    /** Memutar satu musik latar secara berulang; null = hentikan musik. */
    public static void track(String name) {
        wantTrack = name;
        worker.execute(() -> {
            try {
                if (name != null && !muted && name.equals(playingTrack) && music != null) return;
                if (music != null) {
                    music.stop();
                    music.close();
                    music = null;
                    playingTrack = null;
                }
                if (name == null || muted) return;
                byte[] b = load(name);
                if (b == null) return;
                AudioInputStream ais = AudioSystem.getAudioInputStream(new ByteArrayInputStream(b));
                music = AudioSystem.getClip();
                music.open(ais);
                gain(music, -9f + volDb(model.Settings.musicVol));
                music.loop(Clip.LOOP_CONTINUOUSLY);
                playingTrack = name;
            } catch (Throwable e) {
                AppLog.fine("Gagal memutar musik", e);
            }
        });
    }

    /** Suara pengeluaran skill milik owner; suara lama owner yang sama dihentikan dulu. */
    public static void voice(Object owner, String name) {
        if (muted) return;
        worker.execute(() -> {
            try {
                stopNow(owner);
                byte[] b = load(name);
                if (b == null) return;
                AudioInputStream ais = AudioSystem.getAudioInputStream(new ByteArrayInputStream(b));
                Clip c = AudioSystem.getClip();
                c.open(ais);
                gain(c, volDb(model.Settings.voiceVol));
                c.addLineListener(ev -> {
                    if (ev.getType() == LineEvent.Type.STOP) {
                        voices.remove(owner, c);
                        c.close();
                    }
                });
                voices.put(owner, c);
                c.start();
            } catch (Throwable e) {
                AppLog.fine("Gagal memutar suara karakter", e);
            }
        });
    }

    private static void stopNow(Object owner) {
        Clip c = voices.remove(owner);
        if (c != null) {
            try {
                c.stop();
                c.close();
            } catch (Throwable e) {
                AppLog.fine("Gagal menghentikan suara", e);
            }
        }
    }

    /** Menghentikan suara skill milik satu pemilik (skill dibatalkan). */
    public static void stopVoice(Object owner) {
        worker.execute(() -> stopNow(owner));
    }

    /** Menghentikan semua suara skill (keluar dari arena). */
    public static void stopAllVoices() {
        worker.execute(() -> {
            for (Object o : voices.keySet().toArray()) stopNow(o);
        });
    }

    public static void toggleMute() {
        muted = !muted;
        track(wantTrack);
    }
}
