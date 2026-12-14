package logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringWriter;
import java.util.List;
import model.Score;
import org.junit.jupiter.api.Test;

/** Menguji ekspor CSV/TXT. ATRIBUSI AI (Claude): dibuat dengan bantuan AI. */
class ScoreExporterTest {
    private static Score s(String player, String hero) {
        Score x = new Score();
        x.player = player;
        x.hero = hero;
        x.rounds = 3;
        x.seconds = 125;
        x.kills = 7;
        x.score = 500;
        x.when = "2026-12-09";
        return x;
    }

    @Test
    void csvMemakaiKutipBilaAdaKoma() {
        assertEquals("\"a,b\"", ScoreExporter.csv("a,b"));
        assertEquals("\"a\"\"b\"", ScoreExporter.csv("a\"b"));
        assertEquals("", ScoreExporter.csv(null));
    }

    @Test
    void csvBerisiJudulDanBaris() throws IOException {
        StringWriter w = new StringWriter();
        ScoreExporter.writeCsv(List.of(s("Budi, S", "MULYONO")), w);
        String out = w.toString();
        assertTrue(out.startsWith("\uFEFFNo,Pemain,Karakter"));
        assertTrue(out.contains("1,\"Budi, S\",MULYONO,3,02:05,7,500,2026-12-09"));
    }

    @Test
    void teksBerisiJudulLaporan() throws IOException {
        StringWriter w = new StringWriter();
        ScoreExporter.writeText(List.of(s("Budi", "MULYONO")), w);
        assertTrue(w.toString().contains("PAPAN SKOR INDOPRIDE COMBAT"));
        assertTrue(w.toString().contains("MULYONO"));
    }
}
