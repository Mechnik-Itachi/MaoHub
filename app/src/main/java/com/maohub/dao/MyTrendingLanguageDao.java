package com.maohub.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface MyTrendingLanguageDao {

    @Insert
    long insert(MyTrendingLanguage entity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrReplace(MyTrendingLanguage entity);

    @Insert
    void insertInTx(List<MyTrendingLanguage> entities);

    @Update
    void update(MyTrendingLanguage entity);

    @Delete
    void delete(MyTrendingLanguage entity);

    @Query("SELECT * FROM MyTrendingLanguage WHERE `slug` = :key")
    MyTrendingLanguage load(String key);

    @Query("SELECT * FROM MyTrendingLanguage")
    List<MyTrendingLanguage> loadAll();

    @Query("DELETE FROM MyTrendingLanguage WHERE `slug` = :key")
    void deleteByKey(String key);

    @Query("DELETE FROM MyTrendingLanguage")
    void deleteAll();

    @Query("SELECT * FROM MyTrendingLanguage ORDER BY `order` ASC")
    List<MyTrendingLanguage> listByOrder();
}
