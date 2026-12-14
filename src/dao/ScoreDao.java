package dao;

import exception.DatabaseException;
import java.util.List;
import model.Score;

/** Akses data papan skor (tabel scores). */
public interface ScoreDao extends Dao<Score> {
    /** Skor tertinggi lebih dulu (lalu waktu bertahan terlama), maksimal {@code limit} baris. */
    List<Score> top(int limit) throws DatabaseException;

    /** {skor terbaik, babak terjauh, jumlah main} milik satu akun. */
    int[] statsOf(int userId) throws DatabaseException;
}
