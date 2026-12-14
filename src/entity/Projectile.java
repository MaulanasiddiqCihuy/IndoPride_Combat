package entity;

import java.awt.Graphics2D;

/**
 * Induk semua proyektil / efek skill (bola energi, semut raksasa, laser, dst).
 * Setiap turunan wajib menentukan sendiri cara bergerak + mengenai musuh ({@link #update}) dan
 * cara menggambarnya ({@link #draw}); pemanggil cukup memproses daftar {@code Projectile}
 * secara polimorfik tanpa memeriksa jenisnya.
 *
 * <p>ATRIBUSI AI (Claude): kelas dijadikan abstract dengan bantuan AI (syarat 1); perilaku bola energi
 * lama dipindah ke {@link EnergyBall} tanpa mengubah isinya.</p>
 */
public abstract class Projectile extends GameObject {
    public final double damage;
    public final Fighter owner;
    public boolean alive = true;

    protected Projectile(double x, double y, double vx, double damage, Fighter owner) {
        super(x, y, vx);
        this.damage = damage;
        this.owner = owner;
    }

    // ATRIBUSI AI (Claude): implementasi GameObject.
    @Override
    public boolean isActive() {
        return alive;
    }

    @Override
    public java.awt.geom.Rectangle2D.Double bounds() {
        return logic.Collision.centeredBox(x, y, 28, 28);
    }

    /** Menggerakkan proyektil satu langkah dan memberi damage bila mengenai {@code target}. */
    public abstract void update(Fighter target);

    /** Menggambar proyektil. */
    public abstract void draw(Graphics2D g, long tick);
}
