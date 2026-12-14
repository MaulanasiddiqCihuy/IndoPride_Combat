package controller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fake.InMemoryScoreDao;
import java.util.List;
import model.Score;
import org.junit.jupiter.api.Test;

/** Menguji simpan skor dan peringkat memakai DAO palsu. ATRIBUSI AI (Claude): dibuat dengan bantuan AI. */
class ScoreControllerTest {
    @Test
    void peringkatMemakaiSkorTerbaikTiapPemain() throws Exception {
        InMemoryScoreDao dao = new InMemoryScoreDao();
        ScoreController c = new ScoreController(dao);
        c.saveRun(1, "MULYONO", 5, 40, 300, 1200);
        c.saveRun(1, "MEGACHAN", 3, 20, 100, 400);
        c.saveRun(2, "KANG DM", 4, 30, 200, 900);
        dao.rows.get(0).player = "Developer";
        dao.rows.get(1).player = "Developer";
        dao.rows.get(2).player = "cecep";
        List<Score> r = c.ranking(10);
        assertEquals(2, r.size());
        assertEquals(1200, r.get(0).score);
        assertEquals("cecep", r.get(1).player);
    }

    @Test
    void statistikAkun() throws Exception {
        InMemoryScoreDao dao = new InMemoryScoreDao();
        ScoreController c = new ScoreController(dao);
        c.saveRun(7, "A", 2, 1, 10, 100);
        c.saveRun(7, "A", 6, 1, 10, 300);
        assertEquals(300, dao.statsOf(7)[0]);
        assertEquals(6, dao.statsOf(7)[1]);
        assertEquals(2, dao.statsOf(7)[2]);
    }
}
