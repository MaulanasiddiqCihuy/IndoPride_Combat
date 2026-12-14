package logic;

import java.awt.geom.Rectangle2D;

/**
 * Deteksi tabrakan kotak (hitbox), dipisah dari kode gambar agar dapat diuji JUnit.
 *
 * <p>ATRIBUSI AI (Claude): kelas pembantu tabrakan dibuat dengan bantuan AI dan dipakai EnergyBall.</p>
 */
public final class Collision {
    private Collision() {
    }

    /** Kotak berpusat di (cx, cy) dengan lebar w dan tinggi h. */
    public static Rectangle2D.Double centeredBox(double cx, double cy, double w, double h) {
        return new Rectangle2D.Double(cx - w / 2, cy - h / 2, w, h);
    }

    /** True bila dua kotak saling tumpang tindih (sisi yang hanya bersentuhan TIDAK dihitung). */
    public static boolean overlaps(Rectangle2D a, Rectangle2D b) {
        return a.intersects(b);
    }
}
