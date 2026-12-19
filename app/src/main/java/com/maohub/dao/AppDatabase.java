package com.maohub.dao;

import androidx.room.Database;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;

@Database(entities = {Trace.class, TraceUser.class, TraceRepo.class, Bookmark.class, BookMarkUser.class, BookMarkRepo.class, LocalUser.class, LocalRepo.class, EditDraft.class, MyTrendingLanguage.class, AuthUser.class}, version = 1, exportSchema = false)
@TypeConverters(Converters.class)
public abstract class AppDatabase extends RoomDatabase {

    public abstract TraceDao traceDao();
    public abstract TraceUserDao traceUserDao();
    public abstract TraceRepoDao traceRepoDao();
    public abstract BookmarkDao bookmarkDao();
    public abstract BookMarkUserDao bookMarkUserDao();
    public abstract BookMarkRepoDao bookMarkRepoDao();
    public abstract LocalUserDao localUserDao();
    public abstract LocalRepoDao localRepoDao();
    public abstract EditDraftDao editDraftDao();
    public abstract MyTrendingLanguageDao myTrendingLanguageDao();
    public abstract AuthUserDao authUserDao();
}
