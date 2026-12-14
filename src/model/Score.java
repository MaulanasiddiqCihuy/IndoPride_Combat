package model;

/** Satu baris papan skor (tabel scores digabung dengan nama pemain). Dipindah dari Db.Score. */
public class Score {
    public int id, userId;
    public String player, hero, when;
    public int rounds, kills, seconds, score;
}
