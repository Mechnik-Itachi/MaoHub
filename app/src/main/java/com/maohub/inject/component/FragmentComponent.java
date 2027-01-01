

package com.maohub.inject.component;

import com.maohub.inject.FragmentScope;
import com.maohub.inject.module.FragmentModule;
import com.maohub.ui.fragment.CollectionsFragment;
import com.maohub.ui.fragment.LabelManageFragment;
import com.maohub.ui.fragment.LanguagesEditorFragment;
import com.maohub.ui.fragment.ActionsFragment;
import com.maohub.ui.fragment.JobsFragment;
import com.maohub.ui.fragment.LogFragment;
import com.maohub.ui.fragment.StepsFragment;
import com.maohub.ui.fragment.ActivityFragment;
import com.maohub.ui.fragment.BookmarksFragment;
import com.maohub.ui.fragment.CommitFilesFragment;
import com.maohub.ui.fragment.CommitsFragment;
import com.maohub.ui.fragment.IssueTimelineFragment;
import com.maohub.ui.fragment.IssuesFragment;
import com.maohub.ui.fragment.NotificationsFragment;
import com.maohub.ui.fragment.ProfileInfoFragment;
import com.maohub.ui.fragment.ReleasesFragment;
import com.maohub.ui.fragment.RepoFilesFragment;
import com.maohub.ui.fragment.RepoInfoFragment;
import com.maohub.ui.fragment.RepositoriesFragment;
import com.maohub.ui.fragment.TopicsFragment;
import com.maohub.ui.fragment.TraceFragment;
import com.maohub.ui.fragment.UserListFragment;
import com.maohub.ui.fragment.ViewerFragment;
import com.maohub.ui.fragment.WikiFragment;

import dagger.Component;

/**
 * Created on 2017/7/18.
 *
 * @author ThirtyDegreesRay
 */

@FragmentScope
@Component(modules = FragmentModule.class, dependencies = AppComponent.class)
public interface FragmentComponent {
    void inject(RepositoriesFragment fragment);
    void inject(RepoInfoFragment fragment);
    void inject(RepoFilesFragment fragment);
    void inject(UserListFragment fragment);
    void inject(ViewerFragment fragment);
    void inject(ProfileInfoFragment fragment);
    void inject(ActivityFragment fragment);
    void inject(ReleasesFragment fragment);
    void inject(IssuesFragment fragment);
    void inject(IssueTimelineFragment fragment);
    void inject(CommitsFragment fragment);
    void inject(CommitFilesFragment fragment);
    void inject(NotificationsFragment fragment);
    void inject(BookmarksFragment fragment);
    void inject(TraceFragment fragment);
    void inject(LanguagesEditorFragment fragment);
    void inject(WikiFragment fragment);
    void inject(CollectionsFragment fragment);
    void inject(TopicsFragment fragment);
    void inject(LabelManageFragment fragment);
    void inject(ActionsFragment fragment);
    void inject(JobsFragment fragment);
    void inject(LogFragment fragment);
    void inject(StepsFragment fragment);
    void inject(com.maohub.ui.fragment.SearchScreenFragment fragment);
    void inject(com.maohub.ui.fragment.ProfileScreenFragment fragment);
    void inject(com.maohub.ui.fragment.TrendingScreenFragment fragment);
    void inject(com.maohub.ui.fragment.RepositoryScreenFragment fragment);
    void inject(com.maohub.ui.fragment.IssueScreenFragment fragment);
    void inject(com.maohub.ui.fragment.CommitScreenFragment fragment);
    void inject(com.maohub.ui.fragment.UserScreenFragment fragment);
    void inject(com.maohub.ui.fragment.ReleaseInfoScreenFragment fragment);
        void inject(com.maohub.ui.fragment.SettingsScreenFragment fragment);
}
