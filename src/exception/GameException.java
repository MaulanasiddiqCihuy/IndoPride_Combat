package exception;

/**
 * Induk semua eksepsi buatan sendiri di aplikasi Indopride Combat.
 * Pesan eksepsi ditulis dalam bahasa sederhana supaya bisa langsung ditampilkan ke pemain.
 *
 * <p>ATRIBUSI AI (Claude): hierarki eksepsi (GameException + 3 turunan) dirancang dengan bantuan AI
 * untuk memenuhi syarat 4 panduan proyek; dipakai oleh lapisan DAO, controller, dan view.</p>
 */
public class GameException extends Exception {
    private static final long serialVersionUID = 1L;

    public GameException(String message) {
        super(message);
    }

    public GameException(String message, Throwable cause) {
        super(message, cause);
    }
}
