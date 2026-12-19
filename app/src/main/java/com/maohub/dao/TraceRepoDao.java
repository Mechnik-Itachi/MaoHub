package com.maohub.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface TraceRepoDao {

    @Insert
    long insert(TraceRepo entity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrReplace(TraceRepo entity);

    @Insert
    void insertInTx(List<TraceRepo> entities);

    @Update
    void update(TraceRepo entity);

    @Delete
    void delete(TraceRepo entity);

    @Query("SELECT * FROM TraceRepo WHERE `id` = :key")
    TraceRepo load(long key);

    @Query("SELECT * FROM TraceRepo")
    List<TraceRepo> loadAll();

    @Query("DELETE FROM TraceRepo WHERE `id` = :key")
    void deleteByKey(long key);

    @Query("DELETE FROM TraceRepo")
    void deleteAll();

    @Query("SELECT * FROM TraceRepo ORDER BY `latestTime` DESC LIMIT :limit OFFSET :offset")
    List<TraceRepo> listByLatestTime(int limit, int offset);
}
