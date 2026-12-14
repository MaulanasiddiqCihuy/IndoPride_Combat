package logic;

import java.io.IOException;
import java.io.Writer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import model.Score;

/**
 * Menulis papan skor ke format CSV atau teks. Menulis ke {@link Writer} sehingga bisa diuji
 * memakai StringWriter tanpa membuat berkas sungguhan.
 *
 * <p>ATRIBUSI AI (Claude): kode penulisan TXT/CSV dipindah dari ScoreboardPanel ke kelas ini
 * (isi dan format berkas tidak diubah).</p>
 */
public final class ScoreExporter {
    private ScoreExporter() {
    }

    /** Mengamankan nilai untuk CSV (kutip bila memuat koma, tanda kutip, atau baris baru). */
    public static String csv(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) return "\"" + s.replace("\"", "\"\"") + "\"";
        return s;
    }

    private static String cut(String s, int n) {
        return s == null ? "" : (s.length() > n ? s.substring(0, n) : s);
    }

    /** Menulis CSV (dengan BOM agar terbaca benar di Excel). */
    public static void writeCsv(List<Score> all, Writer w) throws IOException {
        w.write("\uFEFFNo,Pemain,Karakter,Babak,Waktu,Kill,Skor,Tanggal\r\n");
        int n = 1;
        for (Score s : all) {
            w.write(n++ + "," + csv(s.player) + "," + csv(s.hero) + "," + s.rounds + ","
                    + ScoreCalculator.formatTime(s.seconds) + "," + s.kills + "," + s.score + "," + csv(s.when) + "\r\n");
        }
    }

    /** Menulis laporan teks rata kiri. */
    public static void writeText(List<Score> all, Writer w) throws IOException {
        w.write("PAPAN SKOR INDOPRIDE COMBAT - MODE BERTAHAN\r\n");
        w.write("Dicetak: " + new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date()) + "\r\n\r\n");
        w.write(String.format("%-4s %-18s %-18s %-6s %-7s %-5s %-7s%n", "NO", "PEMAIN", "KARAKTER", "BABAK", "WAKTU", "KILL", "SKOR"));
        w.write("------------------------------------------------------------------------\r\n");
        int n = 1;
        for (Score s : all) {
            w.write(String.format("%-4d %-18s %-18s %-6d %-7s %-5d %-7d%n", n++, cut(s.player, 18), cut(s.hero, 18),
                    s.rounds, ScoreCalculator.formatTime(s.seconds), s.kills, s.score));
        }
    }
}
