package com.maohub.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface BookMarkRepoDao {

    @Insert
    long insert(BookMarkRepo entity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrReplace(BookMarkRepo entity);

    @Insert
    void insertInTx(List<BookMarkRepo> entities);

    @Update
    void update(BookMarkRepo entity);

    @Delete
    void delete(BookMarkRepo entity);

    @Query("SELECT * FROM BookMarkRepo WHERE `id` = :key")
    BookMarkRepo load(long key);

    @Query("SELECT * FROM BookMarkRepo")
    List<BookMarkRepo> loadAll();

    @Query("DELETE FROM BookMarkRepo WHERE `id` = :key")
    void deleteByKey(long key);

    @Query("DELETE FROM BookMarkRepo")
    void deleteAll();

    @Query("SELECT * FROM BookMarkRepo ORDER BY `markTime` DESC LIMIT :limit OFFSET :offset")
    List<BookMarkRepo> listByMarkTime(int limit, int offset);
}
