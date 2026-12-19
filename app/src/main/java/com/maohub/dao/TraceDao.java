package com.maohub.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface TraceDao {

    @Insert
    long insert(Trace entity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrReplace(Trace entity);

    @Insert
    void insertInTx(List<Trace> entities);

    @Update
    void update(Trace entity);

    @Delete
    void delete(Trace entity);

    @Query("SELECT * FROM Trace WHERE `id` = :key")
    Trace load(String key);

    @Query("SELECT * FROM Trace")
    List<Trace> loadAll();

    @Query("DELETE FROM Trace WHERE `id` = :key")
    void deleteByKey(String key);

    @Query("DELETE FROM Trace")
    void deleteAll();

    @Query("SELECT * FROM Trace ORDER BY `latestTime` DESC LIMIT :limit OFFSET :offset")
    List<Trace> listByLatestTime(int limit, int offset);
    @Query("SELECT * FROM Trace WHERE `repoId` = :value LIMIT 1")
    Trace findByRepoId(long value);
    @Query("SELECT * FROM Trace WHERE `userId` = :value LIMIT 1")
    Trace findByUserId(String value);
}
