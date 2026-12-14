package entity;

import java.awt.geom.Rectangle2D;

/**
 * Induk semua objek permainan di arena: petarung dan proyektil/efek skill.
 * Tiap turunan menentukan sendiri kapan ia masih aktif dan area mana yang ditempatinya.
 *
 * <p>ATRIBUSI AI (Claude): kelas ini dibuat dengan bantuan AI (syarat kategori Game).</p>
 */
public abstract class GameObject {
    public double x, y, vx;

    protected GameObject(double x, double y, double vx) {
        this.x = x;
        this.y = y;
        this.vx = vx;
    }

    /** True selama objek masih ikut permainan. */
    public abstract boolean isActive();

    /** Kotak yang ditempati objek, dipakai untuk deteksi tabrakan. */
    public abstract Rectangle2D.Double bounds();
}
