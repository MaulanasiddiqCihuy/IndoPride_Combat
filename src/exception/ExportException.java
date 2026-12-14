package exception;

/** Gagal menulis berkas ekspor (papan skor ke TXT / CSV). */
public class ExportException extends GameException {
    private static final long serialVersionUID = 1L;

    public ExportException(String message, Throwable cause) {
        super(message, cause);
    }
}
