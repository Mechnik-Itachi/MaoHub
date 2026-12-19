

package com.maohub.inject.module;

import android.database.sqlite.SQLiteDatabase;
import androidx.annotation.NonNull;

import com.maohub.AppApplication;
import com.maohub.AppConfig;
import androidx.room.Room;
import com.maohub.dao.AppDatabase;
import com.maohub.dao.DaoSession;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;

/**
 * AppModule
 * Created by ThirtyDegreesRay on 2016/8/30 13:52
 */
@Module
public class AppModule {

    private AppApplication application;

    public AppModule(AppApplication application) {
        this.application = application;
    }

    @Provides
    @Singleton
    public AppApplication provideApplication() {
        return application;
    }

    @NonNull
    @Provides
    @Singleton
    public DaoSession provideDaoSession() {
        application.deleteDatabase(AppConfig.DB_NAME);
        AppDatabase db = Room.databaseBuilder(application, AppDatabase.class, AppConfig.DB_NAME + "_room")
                .allowMainThreadQueries()
                .fallbackToDestructiveMigration()
                .build();
        return new DaoSession(db);
    }


}
