package com.maohub.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface TraceUserDao {

    @Insert
    long insert(TraceUser entity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrReplace(TraceUser entity);

    @Insert
    void insertInTx(List<TraceUser> entities);

    @Update
    void update(TraceUser entity);

    @Delete
    void delete(TraceUser entity);

    @Query("SELECT * FROM TraceUser WHERE `login` = :key")
    TraceUser load(String key);

    @Query("SELECT * FROM TraceUser")
    List<TraceUser> loadAll();

    @Query("DELETE FROM TraceUser WHERE `login` = :key")
    void deleteByKey(String key);

    @Query("DELETE FROM TraceUser")
    void deleteAll();

    @Query("SELECT * FROM TraceUser ORDER BY `latestTime` DESC LIMIT :limit OFFSET :offset")
    List<TraceUser> listByLatestTime(int limit, int offset);
}
