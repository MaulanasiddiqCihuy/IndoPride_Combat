package util;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Pencatat kesalahan sederhana. Dipakai di blok catch yang tidak perlu menghentikan aplikasi
 * (mis. gagal menyimpan pengaturan) supaya tidak ada blok catch kosong.
 *
 * <p>ATRIBUSI AI (Claude): dibuat untuk mengganti blok catch kosong (syarat 4).</p>
 */
public final class AppLog {
    private static final Logger LOG = Logger.getLogger("stickfighter");

    private AppLog() {
    }

    /** Mencatat kegagalan kecil yang wajar (mis. perangkat suara tidak ada); tidak tampil secara bawaan. */
    public static void fine(String message, Throwable cause) {
        LOG.log(Level.FINE, message, cause);
    }

    /** Mencatat peringatan beserta penyebabnya; aplikasi tetap berjalan. */
    public static void warn(String message, Throwable cause) {
        LOG.log(Level.WARNING, message, cause);
    }
}
