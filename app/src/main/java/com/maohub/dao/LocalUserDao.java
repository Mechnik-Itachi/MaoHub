package com.maohub.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface LocalUserDao {

    @Insert
    long insert(LocalUser entity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrReplace(LocalUser entity);

    @Insert
    void insertInTx(List<LocalUser> entities);

    @Update
    void update(LocalUser entity);

    @Delete
    void delete(LocalUser entity);

    @Query("SELECT * FROM LocalUser WHERE `login` = :key")
    LocalUser load(String key);

    @Query("SELECT * FROM LocalUser")
    List<LocalUser> loadAll();

    @Query("DELETE FROM LocalUser WHERE `login` = :key")
    void deleteByKey(String key);

    @Query("DELETE FROM LocalUser")
    void deleteAll();
}
