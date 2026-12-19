package com.maohub.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface AuthUserDao {

    @Insert
    long insert(AuthUser entity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrReplace(AuthUser entity);

    @Insert
    void insertInTx(List<AuthUser> entities);

    @Update
    void update(AuthUser entity);

    @Delete
    void delete(AuthUser entity);

    @Query("SELECT * FROM AuthUser WHERE `accessToken` = :key")
    AuthUser load(String key);

    @Query("SELECT * FROM AuthUser")
    List<AuthUser> loadAll();

    @Query("DELETE FROM AuthUser WHERE `accessToken` = :key")
    void deleteByKey(String key);

    @Query("DELETE FROM AuthUser")
    void deleteAll();

    @Query("SELECT * FROM AuthUser WHERE `selected` = 1 LIMIT 1")
    List<AuthUser> listSelected();

    @Query("SELECT * FROM AuthUser LIMIT 1")
    List<AuthUser> listFirst();

    @Query("UPDATE AuthUser SET `selected` = 0")
    void unselectAll();

    @Query("UPDATE AuthUser SET `selected` = 0 WHERE `loginId` = :loginId")
    void unselectByLoginId(String loginId);

    @Query("UPDATE AuthUser SET `selected` = 1 WHERE `loginId` = :loginId")
    void selectByLoginId(String loginId);

    @Query("DELETE FROM AuthUser WHERE `loginId` = :loginId")
    void deleteByLoginId(String loginId);
}
