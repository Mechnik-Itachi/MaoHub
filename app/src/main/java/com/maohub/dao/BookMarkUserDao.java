package com.maohub.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface BookMarkUserDao {

    @Insert
    long insert(BookMarkUser entity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrReplace(BookMarkUser entity);

    @Insert
    void insertInTx(List<BookMarkUser> entities);

    @Update
    void update(BookMarkUser entity);

    @Delete
    void delete(BookMarkUser entity);

    @Query("SELECT * FROM BookMarkUser WHERE `login` = :key")
    BookMarkUser load(String key);

    @Query("SELECT * FROM BookMarkUser")
    List<BookMarkUser> loadAll();

    @Query("DELETE FROM BookMarkUser WHERE `login` = :key")
    void deleteByKey(String key);

    @Query("DELETE FROM BookMarkUser")
    void deleteAll();

    @Query("SELECT * FROM BookMarkUser ORDER BY `markTime` DESC LIMIT :limit OFFSET :offset")
    List<BookMarkUser> listByMarkTime(int limit, int offset);
}
