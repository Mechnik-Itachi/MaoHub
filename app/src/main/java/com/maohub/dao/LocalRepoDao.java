package com.maohub.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface LocalRepoDao {

    @Insert
    long insert(LocalRepo entity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrReplace(LocalRepo entity);

    @Insert
    void insertInTx(List<LocalRepo> entities);

    @Update
    void update(LocalRepo entity);

    @Delete
    void delete(LocalRepo entity);

    @Query("SELECT * FROM LocalRepo WHERE `id` = :key")
    LocalRepo load(long key);

    @Query("SELECT * FROM LocalRepo")
    List<LocalRepo> loadAll();

    @Query("DELETE FROM LocalRepo WHERE `id` = :key")
    void deleteByKey(long key);

    @Query("DELETE FROM LocalRepo")
    void deleteAll();
}
