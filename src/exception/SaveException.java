package exception;

// ATRIBUSI AI (Claude): dibuat dengan bantuan AI untuk fitur simpan dan lanjutkan.
/** Gagal menyimpan atau memuat permainan dari berkas. */
public class SaveException extends GameException {
    private static final long serialVersionUID = 1L;

    public SaveException(String message, Throwable cause) {
        super(message, cause);
    }
}
