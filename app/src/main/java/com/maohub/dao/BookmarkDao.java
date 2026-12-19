package com.maohub.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface BookmarkDao {

    @Insert
    long insert(Bookmark entity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrReplace(Bookmark entity);

    @Insert
    void insertInTx(List<Bookmark> entities);

    @Update
    void update(Bookmark entity);

    @Delete
    void delete(Bookmark entity);

    @Query("SELECT * FROM Bookmark WHERE `id` = :key")
    Bookmark load(String key);

    @Query("SELECT * FROM Bookmark")
    List<Bookmark> loadAll();

    @Query("DELETE FROM Bookmark WHERE `id` = :key")
    void deleteByKey(String key);

    @Query("DELETE FROM Bookmark")
    void deleteAll();

    @Query("SELECT * FROM Bookmark ORDER BY `markTime` DESC LIMIT :limit OFFSET :offset")
    List<Bookmark> listByMarkTime(int limit, int offset);
    @Query("SELECT * FROM Bookmark WHERE `repoId` = :value LIMIT 1")
    Bookmark findByRepoId(long value);
    @Query("SELECT * FROM Bookmark WHERE `userId` = :value LIMIT 1")
    Bookmark findByUserId(String value);
}
