package dao;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fake.InMemoryScoreDao;
import fake.InMemoryUserDao;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Menguji Factory DAO. ATRIBUSI AI (Claude): dibuat dengan bantuan AI. */
class DaoFactoryTest {
    @AfterEach
    void kembalikan() {
        DaoFactory.override(null, null);
    }

    @Test
    void bawaanAdalahMySql() {
        assertTrue(DaoFactory.users() instanceof MySqlUserDao);
        assertTrue(DaoFactory.scores() instanceof MySqlScoreDao);
    }

    @Test
    void daoBisaDiganti() {
        InMemoryUserDao u = new InMemoryUserDao();
        InMemoryScoreDao s = new InMemoryScoreDao();
        DaoFactory.override(u, s);
        assertSame(u, DaoFactory.users());
        assertSame(s, DaoFactory.scores());
    }
}
