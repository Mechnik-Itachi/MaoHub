

package com.maohub.inject.component;

import com.maohub.inject.ActivityScope;
import com.maohub.inject.module.ActivityModule;
import com.maohub.ui.activity.CommitDetailActivity;
import com.maohub.ui.activity.EditIssueActivity;
import com.maohub.ui.activity.IssueDetailActivity;
import com.maohub.ui.activity.IssuesActivity;
import com.maohub.ui.activity.LoginActivity;
import com.maohub.ui.activity.MainActivity;
import com.maohub.ui.activity.ProfileActivity;
import com.maohub.ui.activity.ReleaseInfoActivity;
import com.maohub.ui.activity.RepositoryActivity;
import com.maohub.ui.activity.SearchActivity;
import com.maohub.ui.activity.SettingsActivity;
import com.maohub.ui.activity.SplashActivity;
import com.maohub.ui.activity.TrendingActivity;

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
    void inject(SettingsActivity activity);
    void inject(RepositoryActivity activity);
    void inject(ProfileActivity activity);
    void inject(SearchActivity activity);
    void inject(ReleaseInfoActivity activity);
    void inject(IssuesActivity activity);
    void inject(IssueDetailActivity activity);
    void inject(EditIssueActivity activity);
    void inject(CommitDetailActivity activity);
    void inject(TrendingActivity activity);
}
