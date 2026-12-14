package exception;

/** Masukan akun salah: username/password tidak valid, username sudah dipakai, atau login gagal. */
public class AccountException extends GameException {
    private static final long serialVersionUID = 1L;

    public AccountException(String message) {
        super(message);
    }
}
