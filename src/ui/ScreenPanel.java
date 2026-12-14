package ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import game.GameLoop;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Dasar semua layar: game loop di thread terpisah ({@link GameLoop}, ~60 FPS), dan penskalaan otomatis
 * agar tampilan 960x540 tetap proporsional saat jendela diperbesar.
 *
 * <p>ATRIBUSI AI (Claude): Timer lama diganti GameLoop. Thread loop hanya mengatur irama; update() dan
 * repaint() tetap dijalankan di thread tampilan (Swing tidak aman dipakai dari thread lain), dan tick
 * yang masih menumpuk dilewati agar tidak ada antrean.</p>
 */
public abstract class ScreenPanel extends JPanel {
    public static final int W = 960, H = 540;
    protected long tick;
    /** Aksi tombol KEMBALI di layar (null = tidak ada tombol). Posisi tombol: backX, backY (koordinat logis). */
    protected Runnable backAction;
    protected int backX = 8, backY = 500;
    private static final int BACK_W = 124, BACK_H = 36;
    private boolean hoverBack;
    // ATRIBUSI AI (Claude): game loop thread terpisah (lihat game.GameLoop) dibuat dengan bantuan AI.
    private final AtomicBoolean framePending = new AtomicBoolean();
    private final GameLoop loop = new GameLoop("game-loop", 16, this::scheduleFrame);

    /** Dipanggil thread loop tiap ~16 ms: meminta satu frame dijalankan di thread tampilan. */
    private void scheduleFrame() {
        if (!framePending.compareAndSet(false, true)) return;     // frame sebelumnya belum selesai: lewati
        SwingUtilities.invokeLater(() -> {
            try {
                if (loop.isRunning()) {
                    tick++;
                    update();
                    repaint();
                }
            } finally {
                framePending.set(false);
            }
        });
    }

    public ScreenPanel() {
        setPreferredSize(new Dimension(W, H));
        setBackground(Color.BLACK);
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(java.awt.event.MouseEvent e) {
                if (backAction == null) return;
                java.awt.geom.Point2D.Double p = toLogical(e.getPoint());
                if (p.x >= backX && p.x <= backX + BACK_W && p.y >= backY && p.y <= backY + BACK_H) backAction.run();
            }
        });
        addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(java.awt.event.MouseEvent e) {
                java.awt.geom.Point2D.Double p = toLogical(e.getPoint());
                hoverBack = p.x >= backX && p.x <= backX + BACK_W && p.y >= backY && p.y <= backY + BACK_H;
            }
        });
    }

    /** Dipanggil saat layar ditampilkan. */
    public void onShow() {
        tick = 0;
        loop.start();
    }

    /** Dipanggil saat layar disembunyikan. */
    public void onHide() {
        loop.stop();
    }

    /** Mengubah posisi mouse (piksel jendela) menjadi koordinat layar logis 960x540. */
    protected java.awt.geom.Point2D.Double toLogical(java.awt.Point p) {
        double s = Math.min(getWidth() / (double) W, getHeight() / (double) H);
        return new java.awt.geom.Point2D.Double((p.x - (getWidth() - W * s) / 2) / s,
                (p.y - (getHeight() - H * s) / 2) / s);
    }

    protected abstract void update();

    protected abstract void draw(Graphics2D g);

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        double s = Math.min(getWidth() / (double) W, getHeight() / (double) H);
        g.translate((getWidth() - W * s) / 2, (getHeight() - H * s) / 2);
        g.scale(s, s);
        g.clipRect(0, 0, W, H);
        draw(g);
        drawBackButton(g);
        g.dispose();
    }

    private void drawBackButton(Graphics2D g) {
        if (backAction == null) return;
        boolean hot = hoverBack;
        UI.imageButton(g, UI.RECT, backX, backY, BACK_W, BACK_H, "KEMBALI", 18, hot, true);
    }
}
