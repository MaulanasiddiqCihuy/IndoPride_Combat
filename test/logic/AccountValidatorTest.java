package logic;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import exception.AccountException;
import org.junit.jupiter.api.Test;

/** Menguji aturan username/password. ATRIBUSI AI (Claude): dibuat dengan bantuan AI. */
class AccountValidatorTest {
    @Test
    void nilaiBatas_username3Sampai20Karakter() throws Exception {
        assertThrows(AccountException.class, () -> AccountValidator.validateUsername("ab"));
        assertEquals("abc", AccountValidator.validateUsername("ABC"));
        assertDoesNotThrow(() -> AccountValidator.validateUsername("a".repeat(20)));
        assertThrows(AccountException.class, () -> AccountValidator.validateUsername("a".repeat(21)));
    }

    @Test
    void keadaanGagal_pesanMudahDipahami() {
        AccountException e = assertThrows(AccountException.class, () -> AccountValidator.validateUsername("a b!"));
        assertEquals("USERNAME 3-20 HURUF/ANGKA", e.getMessage());
        assertThrows(AccountException.class, () -> AccountValidator.validateUsername(null));
    }

    @Test
    void nilaiBatas_passwordMinimal3() {
        assertThrows(AccountException.class, () -> AccountValidator.validatePassword("12"));
        assertDoesNotThrow(() -> AccountValidator.validatePassword("123"));
    }
}
