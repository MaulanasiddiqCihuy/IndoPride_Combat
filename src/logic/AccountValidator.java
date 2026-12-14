package logic;

import exception.AccountException;

/**
 * Aturan username dan password. Melempar {@link AccountException} dengan pesan yang mudah dipahami.
 *
 * <p>ATRIBUSI AI (Claude): aturan lama dari Db.register dipindah ke kelas ini agar dapat diuji.</p>
 */
public final class AccountValidator {
    private AccountValidator() {
    }

    /** Username 3-20 karakter huruf kecil/angka/garis bawah (huruf besar dikecilkan). Mengembalikan bentuk baku. */
    public static String validateUsername(String username) throws AccountException {
        String u = username == null ? "" : username.trim().toLowerCase();
        if (!u.matches("[a-z0-9_]{3,20}")) throw new AccountException("USERNAME 3-20 HURUF/ANGKA");
        return u;
    }

    /** Password minimal 3 karakter. */
    public static void validatePassword(String password) throws AccountException {
        if (password == null || password.length() < 3) throw new AccountException("PASSWORD MINIMAL 3 KARAKTER");
    }
}
