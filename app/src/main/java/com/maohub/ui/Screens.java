package com.maohub.ui;

import com.maohub.mvp.model.Repository;
import com.maohub.mvp.model.RepoCommit;
import com.maohub.mvp.model.Release;
import com.maohub.mvp.model.Issue;
import com.maohub.AppData;
import android.content.ContextWrapper;
import android.app.Activity;

import android.content.Context;
import android.os.Bundle;

import com.google.gson.Gson;
import com.maohub.R;
import com.maohub.mvp.model.Collection;
import com.maohub.mvp.model.Topic;
import com.maohub.mvp.model.WorkflowJob;
import com.maohub.mvp.model.WorkflowRun;
import com.maohub.ui.activity.MainActivity;
import com.maohub.ui.fragment.*;
import com.maohub.util.AppOpener;
import com.maohub.util.BundleHelper;

/** Открытие экранов внутри MainActivity. */
public final class Screens {

    private Screens() {}

    private static MainActivity find(Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof MainActivity) return (MainActivity) context;
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }

    private static MainActivity main(Context context) {
        return find(context);
    }

    /** Не из MainActivity (редактор и т.п.): в браузер, чтобы не закрыть то, что под ним. */
    private static boolean openedInBrowser(Context context, String url) {
        if (find(context) != null) return false;
        AppOpener.openInCustomTabsOrBrowser(context, url);
        return true;
    }

    private static final String GITHUB = "https://github.com/";

    public static void run(Activity a, String user, String repo, WorkflowRun run, boolean canWrite) {
        JobsFragment jobs = JobsFragment.create(user, repo, run.getId(), new Gson().toJson(run));
        jobs.getArguments().putBoolean("canWrite", canWrite);
        main(a).pushScreen(SimpleScreenFragment.create(R.string.app_name, jobs)
                .withTitle("#" + run.getRunNumber())
                .withSubtitle(user + "/" + repo)
                .withMenu(R.menu.menu_run), "sub");
    }

    public static void steps(Activity a, String user, String repo, WorkflowJob job) {
        main(a).pushScreen(SimpleScreenFragment.create(R.string.app_name,
                        StepsFragment.create(user, repo, job.getId(), new Gson().toJson(job)))
                .withTitle(job.getName())
                .withSubtitle(user + "/" + repo), "sub");
    }

    public static void log(Activity a, String user, String repo, long jobId,
                           String jobJson, int stepIndex, String title) {
        main(a).pushScreen(SimpleScreenFragment.create(R.string.app_name,
                        LogFragment.create(user, repo, jobId, jobJson, stepIndex))
                .withTitle(title)
                .withSubtitle(user + "/" + repo), "sub");
    }

    public static void wiki(Activity a, String owner, String repo) {
        main(a).pushScreen(SimpleScreenFragment
                .create(R.string.recent_wiki_updates, WikiFragment.create(owner, repo))
                .withSubtitle(owner + "/" + repo), "sub");
    }

    public static void history(Activity a) {
        main(a).openScreen(SimpleScreenFragment
                .create(R.string.trace, TraceFragment.create())
                .withMenu(R.menu.menu_history), "history");
    }

    public static void bookmarks(Activity a) {
        main(a).openScreen(new BookmarksScreenFragment(), "bookmarks");
    }

    public static void drafts(Activity a) {
        main(a).openScreen(SimpleScreenFragment
                .create(R.string.drafts, DraftsFragment.create()), "drafts");
    }

    public static void pinEdit(Activity a) {
        main(a).openScreen(SimpleScreenFragment
                .create(R.string.home_pinned_edit_title, new PinEditFragment())
                .withMenu(R.menu.menu_pin_edit), "pinned");
    }

    public static void tileEdit(Activity a) {
        main(a).openScreen(SimpleScreenFragment
                .create(R.string.home_tiles_edit, new TileEditFragment())
                .withMenu(R.menu.menu_tile_edit), "tiles");
    }

    public static void notifications(Activity a) {
        main(a).openScreen(new NotificationsScreenFragment(), "notifications");
    }

    public static void releases(Context c, String owner, String repo) {
        if (openedInBrowser(c, GITHUB + owner + "/" + repo + "/releases")) return;
        main(c).pushScreen(SimpleScreenFragment
                .create(R.string.releases, ReleasesFragment.create(owner, repo))
                .withSubtitle(owner + "/" + repo), "sub");
    }

    public static void about(Activity a) {
        main(a).pushScreen(SimpleScreenFragment.create(R.string.about, new AboutFragment()), "sub");
    }

    public static void settings(Activity a) {
        main(a).pushScreen(new SettingsScreenFragment(), "sub");
    }

    public static void search(Activity a) {
        main(a).openScreen(new SearchScreenFragment(), "search");
    }

    public static void trending(Activity a) {
        main(a).openScreen(new TrendingScreenFragment(), "trending");
    }

    public static void userList(Activity a, UserListFragment.UserListType type, String user) {
        userList(a, type, user, null);
    }

    public static void userList(Activity a, UserListFragment.UserListType type,
                                String user, String repo) {
        int title = type == UserListFragment.UserListType.STARGAZERS ? R.string.stargazers
                : type == UserListFragment.UserListType.WATCHERS ? R.string.watchers
                : type == UserListFragment.UserListType.FOLLOWERS ? R.string.followers
                : type == UserListFragment.UserListType.FOLLOWING ? R.string.following
                : type == UserListFragment.UserListType.ORG_MEMBERS ? R.string.members
                : R.string.users;
        main(a).pushScreen(SimpleScreenFragment
                .create(title, UserListFragment.create(type, user, repo))
                .withSubtitle(repo == null ? user : user + "/" + repo), "sub");
    }

    public static void repoList(Context c, RepositoriesFragment.RepositoriesType type, String user) {
        openRepoList(c, BundleHelper.builder().put("type", type).put("user", user).build());
    }

    public static void collection(Context c, Collection collection) {
        openRepoList(c, BundleHelper.builder()
                .put("type", RepositoriesFragment.RepositoriesType.COLLECTION)
                .put("collection", collection)
                .build());
    }

    public static void topic(Context c, Topic topic) {
        openRepoList(c, BundleHelper.builder()
                .put("type", RepositoriesFragment.RepositoriesType.TOPIC)
                .put("topic", topic)
                .build());
    }

    public static void forks(Context c, String user, String repo) {
        openRepoList(c, BundleHelper.builder()
                .put("type", RepositoriesFragment.RepositoriesType.FORKS)
                .put("user", user)
                .put("repo", repo)
                .build());
    }

    private static void openRepoList(Context c, Bundle args) {
        main(c).pushScreen(RepoListScreenFragment.create(args), "sub");
    }

    public static void repository(Context c, String owner, String repo) {
        if (openedInBrowser(c, GITHUB + owner + "/" + repo)) return;
        openRepository(c, BundleHelper.builder().put("owner", owner).put("repoName", repo).build());
    }

    public static void repository(Context c, Repository repository) {
        if (openedInBrowser(c, repository.getHtmlUrl())) return;
        openRepository(c, BundleHelper.builder().put("repository", repository).build());
    }

    private static void openRepository(Context c, Bundle args) {
        main(c).pushScreen(RepositoryScreenFragment.create(args), "repository");
    }

    public static void profile(Context c, String login) {
        profile(c, login, null);
    }

    public static void profile(Context c, String login, String avatar) {
        if (openedInBrowser(c, GITHUB + login)) return;
        if (login.equals(AppData.INSTANCE.getLoggedUser().getLogin())) {
            main(c).openScreen(ProfileScreenFragment.create(login, avatar), "profile");
        } else {
            main(c).pushScreen(UserScreenFragment.create(login, avatar), "user");
        }
    }

    public static void releaseInfo(Context c, String owner, String repo, String tag) {
        if (openedInBrowser(c, GITHUB + owner + "/" + repo + "/releases/tag/" + tag)) return;
        openReleaseInfo(c, BundleHelper.builder()
                .put("tagName", tag).put("owner", owner).put("repoName", repo).build());
    }

    public static void releaseInfo(Context c, String owner, String repo, Release release) {
        openReleaseInfo(c, BundleHelper.builder()
                .put("release", release).put("owner", owner).put("repoName", repo).build());
    }

    private static void openReleaseInfo(Context c, Bundle args) {
        main(c).pushScreen(ReleaseInfoScreenFragment.create(args), "sub");
    }

    public static void userIssues(Context c) {
        main(c).openScreen(new IssuesScreenFragment(), "issues");
    }

    public static void repoIssues(Context c, String owner, String repo) {
        main(c).pushScreen(IssuesScreenFragment.createForRepo(owner, repo), "issues");
    }

    public static void issue(Context c, Issue issue) {
        openIssue(c, BundleHelper.builder().put("issue", issue).build());
    }

    public static void issue(Context c, String url) {
        if (openedInBrowser(c, url)) return;
        openIssue(c, BundleHelper.builder().put("issueUrl", url).build());
    }

    public static void issue(Context c, String owner, String repo, int number) {
        openIssue(c, BundleHelper.builder()
                .put("owner", owner).put("repoName", repo).put("issueNumber", number).build());
    }

    private static void openIssue(Context c, Bundle args) {
        main(c).pushScreen(IssueScreenFragment.create(args), "issue");
    }

    public static void commit(Context c, String url) {
        if (openedInBrowser(c, url)) return;
        openCommit(c, BundleHelper.builder().put("commitUrl", url).build());
    }

    public static void commit(Context c, String user, String repo, String sha) {
        commit(c, user, repo, sha, (String) null);
    }

    public static void commit(Context c, String user, String repo, String sha, String avatarUrl) {
        openCommit(c, BundleHelper.builder()
                .put("user", user).put("repo", repo)
                .put("commitSha", sha).put("userAvatarUrl", avatarUrl).build());
    }

    public static void commit(Context c, String user, String repo, RepoCommit commit) {
        openCommit(c, BundleHelper.builder()
                .put("user", user).put("repo", repo).put("commit", commit).build());
    }

    private static void openCommit(Context c, Bundle args) {
        main(c).pushScreen(CommitScreenFragment.create(args), "commit");
    }

    public static void commits(Context c, String user, String repo, String branch) {
        openCommits(c, CommitsFragment.createForRepo(user, repo, branch),
                c.getString(R.string.commits) + " " + branch, user + "/" + repo);
    }

    public static void compare(Context c, String user, String repo, String before, String head) {
        openCommits(c, CommitsFragment.createForCompare(user, repo, before, head),
                c.getString(R.string.compare), user + "/" + repo);
    }

    private static void openCommits(Context c, CommitsFragment content,
                                    String title, String subtitle) {
        main(c).pushScreen(SimpleScreenFragment.create(R.string.commits, content)
                .withTitle(title)
                .withSubtitle(subtitle), "sub");
    }
}
