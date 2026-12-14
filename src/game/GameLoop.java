package game;

/**
 * Game loop yang berjalan di THREAD TERPISAH dan aman dihentikan (Job Sheet 10).
 *
 * <p>Thread ini hanya mengatur irama waktu (tiap {@code periodMs} milidetik memanggil {@code tickAction}).
 * Aman dihentikan karena: flag {@code running} bersifat volatile, {@link #stop()} membangunkan thread
 * yang sedang tidur lewat interrupt lalu menunggunya selesai (join), dan thread berstatus daemon
 * sehingga tidak menahan aplikasi saat jendela ditutup.</p>
 *
 * <p>ATRIBUSI AI (Claude): kelas ini dirancang dengan bantuan AI untuk menggantikan javax.swing.Timer
 * (yang berjalan di thread tampilan) pada ScreenPanel (syarat 6 dan syarat khusus game).</p>
 */
public class GameLoop implements Runnable {
    private final String name;
    private final long periodNanos;
    private final Runnable tickAction;
    private volatile boolean running;
    private Thread thread;

    /**
     * @param name       nama thread (muncul di debugger)
     * @param periodMs   jeda antar tick dalam milidetik (16 = sekitar 60 kali per detik)
     * @param tickAction pekerjaan tiap tick; harus cepat dan tidak boleh memblokir
     */
    public GameLoop(String name, int periodMs, Runnable tickAction) {
        this.name = name;
        this.periodNanos = periodMs * 1_000_000L;
        this.tickAction = tickAction;
    }

    /** Memulai thread loop. Tidak berbuat apa-apa bila sudah berjalan. */
    public synchronized void start() {
        if (running) return;
        running = true;
        thread = new Thread(this, name);
        thread.setDaemon(true);
        thread.start();
    }

    /** Menghentikan loop dan menunggu thread selesai (maksimal 0,5 detik). */
    public synchronized void stop() {
        running = false;
        Thread t = thread;
        thread = null;
        if (t == null) return;
        t.interrupt();
        if (t != Thread.currentThread()) {
            try {
                t.join(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public boolean isRunning() {
        return running;
    }

    @Override
    public void run() {
        long next = System.nanoTime();
        while (running) {
            tickAction.run();
            next += periodNanos;
            long wait = next - System.nanoTime();
            if (wait > 0) {
                try {
                    Thread.sleep(wait / 1_000_000L, (int) (wait % 1_000_000L));
                } catch (InterruptedException e) {
                    break;                          // stop() dipanggil: keluar dengan rapi
                }
            } else {
                next = System.nanoTime();           // terlambat: jangan mengejar tick yang terlewat
            }
        }
    }
}
