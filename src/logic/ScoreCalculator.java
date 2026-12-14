package logic;

/**
 * Rumus skor mode Bertahan, dipisah dari kode gambar (SurvivalPanel) agar dapat diuji JUnit.
 *
 * <p>ATRIBUSI AI (Claude): hanya memindahkan rumus yang sudah ada di SurvivalPanel ke kelas ini.</p>
 */
public final class ScoreCalculator {
    private ScoreCalculator() {
    }

    /** Skor = poin + 100 per babak yang sudah dilewati + detik bertahan. Babak minimal 1. */
    public static int survivalScore(int points, int round, int seconds) {
        return points + (Math.max(1, round) - 1) * 100 + seconds;
    }

    /** Format waktu mm:ss. */
    public static String formatTime(int seconds) {
        int s = Math.max(0, seconds);
        return String.format("%02d:%02d", s / 60, s % 60);
    }
}
