package dao;

import exception.DatabaseException;
import java.util.List;

/**
 * Kontrak CRUD umum untuk semua DAO (generic).
 *
 * <p>Alasan interface ini dipasang: {@link UserDao} dan {@link ScoreDao} sama-sama butuh operasi
 * CRUD dasar yang identik, dan JUnit perlu mengganti implementasi MySQL dengan versi di memori
 * tanpa mengubah kode pemakainya.</p>
 *
 * <p>ATRIBUSI AI (Claude): rancangan interface generic ini dibuat dengan bantuan AI (syarat 1 dan 7).</p>
 *
 * @param <T> jenis data yang disimpan
 */
public interface Dao<T> {
    /** Membaca satu data berdasarkan id, atau null bila tidak ada. */
    T findById(int id) throws DatabaseException;

    /** Membaca semua data. */
    List<T> findAll() throws DatabaseException;

    /** Menyimpan data baru. */
    void insert(T item) throws DatabaseException;

    /** Menghapus data berdasarkan id. */
    void delete(int id) throws DatabaseException;
}
