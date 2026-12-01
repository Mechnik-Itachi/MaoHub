package com.thirtydegreesray.openhub.dao;

import android.database.Cursor;
import android.database.sqlite.SQLiteStatement;

import org.greenrobot.greendao.AbstractDao;
import org.greenrobot.greendao.Property;
import org.greenrobot.greendao.internal.DaoConfig;
import org.greenrobot.greendao.database.Database;
import org.greenrobot.greendao.database.DatabaseStatement;

/**
 * DAO for table "EDIT_DRAFT".
 */
public class EditDraftDao extends AbstractDao<EditDraft, String> {

    public static final String TABLENAME = "EDIT_DRAFT";

    public static class Properties {
        public final static Property Key = new Property(0, String.class, "key", true, "KEY");
        public final static Property Owner = new Property(1, String.class, "owner", false, "OWNER");
        public final static Property Repo = new Property(2, String.class, "repo", false, "REPO");
        public final static Property Branch = new Property(3, String.class, "branch", false, "BRANCH");
        public final static Property Path = new Property(4, String.class, "path", false, "PATH");
        public final static Property BaseSha = new Property(5, String.class, "baseSha", false, "BASE_SHA");
        public final static Property Content = new Property(6, String.class, "content", false, "CONTENT");
        public final static Property UpdateTime = new Property(7, java.util.Date.class, "updateTime", false, "UPDATE_TIME");
    }

    public EditDraftDao(DaoConfig config) {
        super(config);
    }

    public EditDraftDao(DaoConfig config, DaoSession daoSession) {
        super(config, daoSession);
    }

    /** Creates the underlying database table. */
    public static void createTable(Database db, boolean ifNotExists) {
        String constraint = ifNotExists? "IF NOT EXISTS ": "";
        db.execSQL("CREATE TABLE " + constraint + "\"EDIT_DRAFT\" (" + //
                "\"KEY\" TEXT PRIMARY KEY NOT NULL ," + // 0: key
                "\"OWNER\" TEXT NOT NULL ," + // 1: owner
                "\"REPO\" TEXT NOT NULL ," + // 2: repo
                "\"BRANCH\" TEXT," + // 3: branch
                "\"PATH\" TEXT NOT NULL ," + // 4: path
                "\"BASE_SHA\" TEXT," + // 5: baseSha
                "\"CONTENT\" TEXT NOT NULL ," + // 6: content
                "\"UPDATE_TIME\" INTEGER NOT NULL );"); // 7: updateTime
    }

    /** Drops the underlying database table. */
    public static void dropTable(Database db, boolean ifExists) {
        String sql = "DROP TABLE " + (ifExists ? "IF EXISTS " : "") + "\"EDIT_DRAFT\"";
        db.execSQL(sql);
    }

    @Override
    protected final void bindValues(DatabaseStatement stmt, EditDraft entity) {
        stmt.clearBindings();
        stmt.bindString(1, entity.getKey());
        stmt.bindString(2, entity.getOwner());
        stmt.bindString(3, entity.getRepo());

        String branch = entity.getBranch();
        if (branch != null) {
            stmt.bindString(4, branch);
        }
        stmt.bindString(5, entity.getPath());

        String baseSha = entity.getBaseSha();
        if (baseSha != null) {
            stmt.bindString(6, baseSha);
        }
        stmt.bindString(7, entity.getContent());
        stmt.bindLong(8, entity.getUpdateTime().getTime());
    }

    @Override
    protected final void bindValues(SQLiteStatement stmt, EditDraft entity) {
        stmt.clearBindings();
        stmt.bindString(1, entity.getKey());
        stmt.bindString(2, entity.getOwner());
        stmt.bindString(3, entity.getRepo());

        String branch = entity.getBranch();
        if (branch != null) {
            stmt.bindString(4, branch);
        }
        stmt.bindString(5, entity.getPath());

        String baseSha = entity.getBaseSha();
        if (baseSha != null) {
            stmt.bindString(6, baseSha);
        }
        stmt.bindString(7, entity.getContent());
        stmt.bindLong(8, entity.getUpdateTime().getTime());
    }

    @Override
    public String readKey(Cursor cursor, int offset) {
        return cursor.getString(offset + 0);
    }

    @Override
    public EditDraft readEntity(Cursor cursor, int offset) {
        EditDraft entity = new EditDraft( //
            cursor.getString(offset + 0), // key
            cursor.getString(offset + 1), // owner
            cursor.getString(offset + 2), // repo
            cursor.isNull(offset + 3) ? null : cursor.getString(offset + 3), // branch
            cursor.getString(offset + 4), // path
            cursor.isNull(offset + 5) ? null : cursor.getString(offset + 5), // baseSha
            cursor.getString(offset + 6), // content
            new java.util.Date(cursor.getLong(offset + 7)) // updateTime
        );
        return entity;
    }

    @Override
    public void readEntity(Cursor cursor, EditDraft entity, int offset) {
        entity.setKey(cursor.getString(offset + 0));
        entity.setOwner(cursor.getString(offset + 1));
        entity.setRepo(cursor.getString(offset + 2));
        entity.setBranch(cursor.isNull(offset + 3) ? null : cursor.getString(offset + 3));
        entity.setPath(cursor.getString(offset + 4));
        entity.setBaseSha(cursor.isNull(offset + 5) ? null : cursor.getString(offset + 5));
        entity.setContent(cursor.getString(offset + 6));
        entity.setUpdateTime(new java.util.Date(cursor.getLong(offset + 7)));
    }

    @Override
    protected final String updateKeyAfterInsert(EditDraft entity, long rowId) {
        return entity.getKey();
    }

    @Override
    public String getKey(EditDraft entity) {
        if(entity != null) {
            return entity.getKey();
        } else {
            return null;
        }
    }

    @Override
    public boolean hasKey(EditDraft entity) {
        throw new UnsupportedOperationException("Unsupported for entities with a non-null key");
    }

    @Override
    protected final boolean isEntityUpdateable() {
        return true;
    }

}
