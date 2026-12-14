package fake;

import dao.UserDao;
import java.util.ArrayList;
import java.util.List;
import model.User;

/** DAO akun palsu di memori untuk pengujian (tanpa MySQL). ATRIBUSI AI (Claude): dibuat dengan bantuan AI. */
public class InMemoryUserDao implements UserDao {
    public final List<User> rows = new ArrayList<>();
    private int next = 1;

    @Override
    public User findById(int id) {
        for (User u : rows) if (u.id == id) return u;
        return null;
    }

    @Override
    public User findByUsername(String username) {
        for (User u : rows) if (u.username.equals(username)) return u;
        return null;
    }

    @Override
    public User findByCredentials(String username, String passwordHash) {
        for (User u : rows) if (u.username.equals(username) && u.passwordHash.equals(passwordHash)) return u;
        return null;
    }

    @Override
    public List<User> findAll() {
        return new ArrayList<>(rows);
    }

    @Override
    public void insert(User u) {
        u.id = next++;
        u.role = u.role == null ? "PLAYER" : u.role;
        rows.add(u);
    }

    @Override
    public void updateProfile(int id, String displayName, String bio) {
        User u = findById(id);
        if (u != null) {
            u.displayName = displayName;
            u.bio = bio;
        }
    }

    @Override
    public void updateAvatar(int id, byte[] png) {
        User u = findById(id);
        if (u != null) u.avatar = png;
    }

    @Override
    public void updatePassword(int id, String passwordHash) {
        User u = findById(id);
        if (u != null) u.passwordHash = passwordHash;
    }

    @Override
    public void delete(int id) {
        rows.removeIf(u -> u.id == id);
    }
}
