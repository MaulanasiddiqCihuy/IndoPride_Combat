package ui;

import java.awt.Color;

/**
 * Palet warna aplikasi: putih, hitam, dan teal #1f898b (beserta turunan gelap/terang dari teal yang sama).
 *
 * <p>ATRIBUSI AI (Claude): kelas palet dibuat dengan bantuan AI mengikuti warna pilihan pemilik proyek.</p>
 */
public final class Theme {
    private Theme() {
    }

    public static final Color TEAL = new Color(0x1f898b);
    public static final Color TEAL_DK = new Color(0x146466);
    public static final Color TEAL_DEEP = new Color(0x0a3c3e);
    public static final Color TEAL_LT = new Color(0x8fdcdd);
    public static final Color WHITE = Color.WHITE;
    public static final Color BLACK = Color.BLACK;
    public static final Color INK = new Color(0x0c1f20);          // hitam kebiruan untuk teks di atas putih
}
