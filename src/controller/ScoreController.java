package controller;

import dao.DaoFactory;
import dao.ScoreDao;
import exception.DatabaseException;
import exception.ExportException;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import logic.ScoreBoard;
import logic.ScoreExporter;
import model.Score;

/**
 * Controller papan skor: simpan skor, ambil peringkat, dan ekspor ke berkas.
 *
 * <p>ATRIBUSI AI (Claude): dibuat dengan bantuan AI agar ScoreboardPanel dan SurvivalPanel tidak memanggil
 * DAO langsung (syarat 7); kode ekspor dipindah dari ScoreboardPanel.</p>
 */
public class ScoreController {
    private final ScoreDao scores;

    /** Memakai DAO dari {@link DaoFactory}. */
    public ScoreController() {
        this(null);
    }

    /** Untuk pengujian. */
    public ScoreController(ScoreDao scores) {
        this.scores = scores;
    }

    private ScoreDao dao() {
        return scores != null ? scores : DaoFactory.scores();
    }

    /** Menyimpan hasil satu permainan mode Bertahan. */
    public void saveRun(int userId, String hero, int rounds, int kills, int seconds, int score) throws DatabaseException {
        Score s = new Score();
        s.userId = userId;
        s.hero = hero;
        s.rounds = rounds;
        s.kills = kills;
        s.seconds = seconds;
        s.score = score;
        dao().insert(s);
    }

    /** Peringkat: skor terbaik tiap pemain, {@code limit} baris teratas. */
    public List<Score> ranking(int limit) throws DatabaseException {
        return ScoreBoard.bestPerPlayer(dao().top(5000), limit);
    }

    /** Mencetak seluruh papan skor (maks 1000 baris) ke berkas TXT atau CSV. */
    public void export(File file, boolean asCsv) throws DatabaseException, ExportException {
        List<Score> all = ranking(1000);
        try (Writer w = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            if (asCsv) ScoreExporter.writeCsv(all, w);
            else ScoreExporter.writeText(all, w);
        } catch (IOException e) {
            throw new ExportException("GAGAL MENYIMPAN FILE", e);
        }
    }
}
