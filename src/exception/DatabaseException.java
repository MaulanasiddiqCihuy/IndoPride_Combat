package exception;

/** Gagal berbicara dengan database MySQL (belum menyala, driver belum ada, query gagal). */
public class DatabaseException extends GameException {
    private static final long serialVersionUID = 1L;

    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
