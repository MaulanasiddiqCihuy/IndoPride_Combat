package dao;

import exception.DatabaseException;
import model.User;

/** Akses data akun pemain (tabel users). */
public interface UserDao extends Dao<User> {
    /** Mencari akun dengan username + hash password yang cocok, atau null. */
    User findByCredentials(String username, String passwordHash) throws DatabaseException;

    /** Mencari akun berdasarkan username, atau null. */
    User findByUsername(String username) throws DatabaseException;

    /** UPDATE nama tampil dan bio. */
    void updateProfile(int id, String displayName, String bio) throws DatabaseException;

    /** UPDATE foto profil (PNG). */
    void updateAvatar(int id, byte[] png) throws DatabaseException;

    /** UPDATE password (sudah berupa hash). */
    void updatePassword(int id, String passwordHash) throws DatabaseException;
}
