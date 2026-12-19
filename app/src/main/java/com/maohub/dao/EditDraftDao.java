package com.maohub.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface EditDraftDao {

    @Insert
    long insert(EditDraft entity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrReplace(EditDraft entity);

    @Insert
    void insertInTx(List<EditDraft> entities);

    @Update
    void update(EditDraft entity);

    @Delete
    void delete(EditDraft entity);

    @Query("SELECT * FROM EditDraft WHERE `key` = :key")
    EditDraft load(String key);

    @Query("SELECT * FROM EditDraft")
    List<EditDraft> loadAll();

    @Query("DELETE FROM EditDraft WHERE `key` = :key")
    void deleteByKey(String key);

    @Query("DELETE FROM EditDraft")
    void deleteAll();

    @Query("SELECT * FROM EditDraft ORDER BY `updateTime` DESC")
    List<EditDraft> listByUpdateTime();
}
