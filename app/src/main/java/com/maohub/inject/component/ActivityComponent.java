

package com.maohub.inject.component;

import com.maohub.inject.ActivityScope;
import com.maohub.inject.module.ActivityModule;
import com.maohub.ui.activity.EditIssueActivity;
import com.maohub.ui.activity.LoginActivity;
import com.maohub.ui.activity.MainActivity;
import com.maohub.ui.activity.SplashActivity;

import dagger.Component;

/**
 * ActivityComponent
 * Created by ThirtyDegreesRay on 2016/8/30 14:56
 */
@ActivityScope
@Component(modules = ActivityModule.class, dependencies = AppComponent.class)
public interface ActivityComponent {
    void inject(SplashActivity activity);
    void inject(LoginActivity activity);
    void inject(MainActivity activity);
    void inject(EditIssueActivity activity);
}
