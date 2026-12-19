package com.maohub.dao;

public class DaoSession {

    private final AppDatabase db;

    public DaoSession(AppDatabase db) {
        this.db = db;
    }

    public AppDatabase getDatabase() {
        return db;
    }

    public TraceDao getTraceDao() {
        return db.traceDao();
    }

    public TraceUserDao getTraceUserDao() {
        return db.traceUserDao();
    }

    public TraceRepoDao getTraceRepoDao() {
        return db.traceRepoDao();
    }

    public BookmarkDao getBookmarkDao() {
        return db.bookmarkDao();
    }

    public BookMarkUserDao getBookMarkUserDao() {
        return db.bookMarkUserDao();
    }

    public BookMarkRepoDao getBookMarkRepoDao() {
        return db.bookMarkRepoDao();
    }

    public LocalUserDao getLocalUserDao() {
        return db.localUserDao();
    }

    public LocalRepoDao getLocalRepoDao() {
        return db.localRepoDao();
    }

    public EditDraftDao getEditDraftDao() {
        return db.editDraftDao();
    }

    public MyTrendingLanguageDao getMyTrendingLanguageDao() {
        return db.myTrendingLanguageDao();
    }

    public AuthUserDao getAuthUserDao() {
        return db.authUserDao();
    }

    public void runInTx(Runnable runnable) {
        db.runInTransaction(runnable);
    }

    public void clear() {
    }
}
