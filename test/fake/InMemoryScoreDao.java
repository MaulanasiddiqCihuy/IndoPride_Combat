package fake;

import dao.ScoreDao;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import model.Score;

/** DAO skor palsu di memori untuk pengujian. ATRIBUSI AI (Claude): dibuat dengan bantuan AI. */
public class InMemoryScoreDao implements ScoreDao {
    public final List<Score> rows = new ArrayList<>();
    private int next = 1;

    @Override
    public Score findById(int id) {
        for (Score s : rows) if (s.id == id) return s;
        return null;
    }

    @Override
    public List<Score> findAll() {
        return top(Integer.MAX_VALUE);
    }

    @Override
    public void insert(Score s) {
        s.id = next++;
        if (s.player == null) s.player = "user" + s.userId;
        rows.add(s);
    }

    @Override
    public void delete(int id) {
        rows.removeIf(s -> s.id == id);
    }

    @Override
    public List<Score> top(int limit) {
        List<Score> l = new ArrayList<>(rows);
        l.sort(Comparator.comparingInt((Score s) -> s.score).reversed().thenComparing(Comparator.comparingInt((Score s) -> s.seconds).reversed()));
        return l.size() > limit ? new ArrayList<>(l.subList(0, limit)) : l;
    }

    @Override
    public int[] statsOf(int userId) {
        int best = 0, rounds = 0, n = 0;
        for (Score s : rows) {
            if (s.userId != userId) continue;
            best = Math.max(best, s.score);
            rounds = Math.max(rounds, s.rounds);
            n++;
        }
        return new int[]{best, rounds, n};
    }
}
