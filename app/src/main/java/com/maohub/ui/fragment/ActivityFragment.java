

package com.maohub.ui.fragment;

import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import android.view.ContextMenu;
import android.view.MenuItem;
import android.view.View;

import com.maohub.R;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.mvp.contract.IActivityContract;
import com.maohub.mvp.model.ActivityRedirectionModel;
import com.maohub.mvp.model.Event;
import com.maohub.mvp.presenter.ActivityPresenter;
import com.maohub.ui.activity.CommitDetailActivity;
import com.maohub.ui.activity.CommitsListActivity;
import com.maohub.ui.activity.IssueDetailActivity;
import com.maohub.ui.activity.IssuesActivity;
import com.maohub.ui.activity.ProfileActivity;
import com.maohub.ui.activity.ReleaseInfoActivity;
import com.maohub.ui.activity.ReleasesActivity;
import com.maohub.ui.activity.RepositoryActivity;
import com.maohub.ui.adapter.ActivitiesAdapter;
import com.maohub.ui.fragment.base.ListFragment;
import com.maohub.ui.widget.ContextMenuRecyclerView;
import com.maohub.util.BundleHelper;
import com.maohub.util.PrefUtils;

import java.util.ArrayList;

/**
 * Created by ThirtyDegreesRay on 2017/8/23 21:57:23
 */

public class ActivityFragment extends ListFragment<ActivityPresenter, ActivitiesAdapter>
        implements IActivityContract.View {

    public enum ActivityType {
        News, User, Repository, PublicNews
    }

    public static ActivityFragment create(@NonNull ActivityType type, @NonNull String user) {
        return create(type, user, null);
    }

    public static ActivityFragment create(@NonNull ActivityType type, @NonNull String user,
                                          @Nullable String repo) {
        ActivityFragment fragment = new ActivityFragment();
        fragment.setArguments(BundleHelper.builder().put("type", type)
                .put("user", user).put("repo", repo).build());
        return fragment;
    }

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_list;
    }

    @Override
    protected void setupFragmentComponent(AppComponent appComponent) {
        DaggerFragmentComponent.builder()
                .appComponent(appComponent)
                .fragmentModule(new FragmentModule(this))
                .build()
                .inject(this);
    }

    @Override
    protected void initFragment(Bundle savedInstanceState) {
        super.initFragment(savedInstanceState);
        setLoadMoreEnable(true);
        registerForContextMenu(recyclerView);
        if (getArguments().get("type") == ActivityType.User) {
            recyclerView.setAdapter(new androidx.recyclerview.widget.ConcatAdapter(header, adapter));
        }
    }

    @Override
    protected void onReLoadData() {
        mPresenter.loadEvents(true, 1);
    }

    @Override
    protected String getEmptyTip() {
        return getString(R.string.no_activity);
    }

    @Override
    public void onItemClick(int position, @NonNull View view) {
        super.onItemClick(position, view);
        Event event = adapter.getData().get(position);
        if (event.getRepo() == null) {
            ProfileActivity.show(getActivity(), null, event.getActor().getLogin(), event.getActor().getAvatarUrl());
            return;
        }
        //TODO to be better redirection
        String owner = event.getRepo().getFullName().split("/")[0];
        String repoName = event.getRepo().getFullName().split("/")[1];
        switch (event.getType()) {
            case ForkEvent:
                String actorId = event.getActor().getLogin();
                RepositoryActivity.show(getContext(), actorId, event.getRepo().getName());
                break;
            case ReleaseEvent:
                ReleaseInfoActivity.show(getActivity(), owner, repoName,
                        event.getPayload().getRelease().getTagName());
                break;
            case IssueCommentEvent:
            case IssuesEvent:
                IssueDetailActivity.show(getActivity(), owner, repoName,
                        event.getPayload().getIssue().getNumber());
                break;
            case PushEvent:
                if (event.getPayload().getCommits() == null) {
                    RepositoryActivity.show(getContext(), owner, event.getRepo().getName());
                } else if (event.getPayload().getCommits().size() == 1) {
                    View userAvatar = view.findViewById(R.id.user_avatar);
                    CommitDetailActivity.show(getActivity(), owner, repoName,
                            event.getPayload().getCommits().get(0).getSha(), userAvatar,
                            event.getActor().getAvatarUrl());
                } else {
                    CommitsListActivity.showForCompare(getActivity(), owner, repoName,
                            event.getPayload().getBefore(), event.getPayload().getHead());
                }
                break;
            default:
                RepositoryActivity.show(getContext(), owner, event.getRepo().getName());
                break;
        }
    }

    @Override
    public boolean onItemLongClick(int position, @NonNull View view) {
        PrefUtils.set(PrefUtils.ACTIVITY_LONG_CLICK_TIP_ABLE, false);
        return super.onItemLongClick(position, view);
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);
        menu.setHeaderTitle(R.string.go_to);
        ContextMenuRecyclerView.RecyclerViewContextMenuInfo info =
                (ContextMenuRecyclerView.RecyclerViewContextMenuInfo) menuInfo;
        Event event = adapter.getData().get(info.getPosition()
        - (getArguments().get("type") == ActivityType.User ? header.getItemCount() : 0));
        ArrayList<ActivityRedirectionModel> redirectionModels = mPresenter.getRedirectionList(event);
        for (ActivityRedirectionModel model : redirectionModels) {
            addRedirectionMenuItem(menu, model);
        }
    }

    private void addRedirectionMenuItem(ContextMenu menu, ActivityRedirectionModel model) {
        String text = null;
        Intent intent = null;
        String owner = model.getOwner();
        String repo = model.getRepoName();
        switch (model.getType()) {
            case User:
                text = getString(R.string.user) + " " + model.getActor();
                intent = ProfileActivity.createIntent(getActivity(), model.getActor());
                break;
            case Repo:
                text = getString(R.string.repo) + " " + repo;
                intent = RepositoryActivity.createIntent(getActivity(), owner, repo);
                break;
            case Fork:
                text = getString(R.string.forks) + " " + repo;
                intent = RepositoryActivity.createIntent(getActivity(), model.getActor(), repo);
                break;

            case Issues:
                text = getString(R.string.issues_list);
                intent = IssuesActivity.createIntentForRepo(getActivity(), owner, repo);
                break;
            case Issue:
                text = getString(R.string.issue) + " " + model.getIssue().getNumber();
                intent = IssueDetailActivity.createIntent(getActivity(), owner,
                        repo, model.getIssue().getNumber());
                break;

            case Commits:
                text = getString(R.string.commits_list);
                intent = CommitsListActivity.createIntentForRepo(getActivity(), owner,
                        repo, model.getBranch());
                break;
            case CommitCompare:
                text = getString(R.string.compare);
                intent = CommitsListActivity.createIntentForCompare(getActivity(), owner,
                        repo, model.getDiffBefore(), model.getDiffHead());
                break;
            case Commit:
                text = getString(R.string.commit) + " " + model.getCommitSha().substring(0, 7);
                intent = CommitDetailActivity.createIntent(getActivity(), owner,
                        repo, model.getCommitSha());
                break;

            case Releases:
                text = getString(R.string.releases_list);
                intent = ReleasesActivity.createIntent(getActivity(), owner, repo);
                break;
            case Release:
                text = getString(R.string.release) + " " + model.getRelease().getTagName();
                intent = ReleaseInfoActivity.createIntent(getActivity(), owner,
                        repo, model.getRelease().getTagName());
                break;
        }
        menu.add(text).setIntent(intent);
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        if (item.getIntent() != null) {
            startActivity(item.getIntent());
        }
        return true;
    }

    @Override
    protected void onLoadMore(int page) {
        super.onLoadMore(page);
        mPresenter.loadEvents(false, page);
    }

    @Override
    public void showEvents(ArrayList<Event> events) {
        adapter.setData(events);
        postNotifyDataSetChanged();
        if(getCurPage() == 2 && PrefUtils.isActivityLongClickTipAble()){
            showOperationTip(R.string.activity_click_tip);
            PrefUtils.set(PrefUtils.ACTIVITY_LONG_CLICK_TIP_ABLE, false);
        }
    }

    @Override
    public void onFragmentShowed() {
        super.onFragmentShowed();
        if (mPresenter != null) mPresenter.prepareLoadData();
    }

    private final CalendarAdapter header = new CalendarAdapter();

    @Override
    public void showContributions(com.google.gson.JsonObject calendar) {
        if (getContext() == null || recyclerView == null) return;
        boolean atTop = !recyclerView.canScrollVertically(-1);
        header.calendar = calendar;
        header.notifyDataSetChanged();
        if (atTop) recyclerView.scrollToPosition(0);
    }

    @Override
    public void showMonth(String yearMonth, com.google.gson.JsonObject data) {
        if (getContext() == null) return;
        com.google.android.material.bottomsheet.BottomSheetDialog dialog =
                new com.google.android.material.bottomsheet.BottomSheetDialog(getContext());
        android.widget.LinearLayout box = new android.widget.LinearLayout(getContext());
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = Math.round(16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        android.widget.TextView title = new android.widget.TextView(getContext());
        try {
            title.setText(new java.text.SimpleDateFormat("LLLL yyyy").format(
                    new java.text.SimpleDateFormat("yyyy-MM").parse(yearMonth)));
        } catch (java.text.ParseException e) {
            title.setText(yearMonth);
        }
        title.setTextSize(18);
        box.addView(title);

        android.widget.TextView totals = new android.widget.TextView(getContext());
        totals.setText(getString(R.string.month_totals,
                data.get("totalCommitContributions").getAsInt(),
                data.get("totalPullRequestContributions").getAsInt(),
                data.get("totalIssueContributions").getAsInt(),
                data.get("totalRepositoryContributions").getAsInt()));
        totals.setPadding(0, pad / 2, 0, pad / 2);
        box.addView(totals);

        for (com.google.gson.JsonElement element : data.getAsJsonArray("commitContributionsByRepository")) {
            com.google.gson.JsonObject item = element.getAsJsonObject();
            String full = item.getAsJsonObject("repository").get("nameWithOwner").getAsString();
            android.widget.TextView row = new android.widget.TextView(getContext());
            row.setText(full + "  ·  " + item.getAsJsonObject("contributions").get("totalCount").getAsInt());
            row.setTextColor(0xFF00C853);
            row.setPadding(0, pad / 2, 0, pad / 2);
            row.setOnClickListener(v -> {
                dialog.dismiss();
                RepositoryActivity.show(getContext(), full.split("/")[0], full.split("/")[1]);
            });
            box.addView(row);
        }

        android.widget.ScrollView scroll = new android.widget.ScrollView(getContext());
        scroll.addView(box);
        dialog.setContentView(scroll);
        dialog.show();
    }

    private class CalendarAdapter extends androidx.recyclerview.widget.RecyclerView.Adapter<
            androidx.recyclerview.widget.RecyclerView.ViewHolder> {

        com.google.gson.JsonObject calendar;

        @Override
        public int getItemCount() {
            return calendar == null ? 0 : 1;
        }

        @NonNull
        @Override
        public androidx.recyclerview.widget.RecyclerView.ViewHolder onCreateViewHolder(
                @NonNull android.view.ViewGroup parent, int viewType) {
            android.widget.LinearLayout box = new android.widget.LinearLayout(parent.getContext());
            box.setOrientation(android.widget.LinearLayout.VERTICAL);
            int pad = Math.round(16 * getResources().getDisplayMetrics().density);
            box.setPadding(pad, pad, pad, pad);
            box.setLayoutParams(new androidx.recyclerview.widget.RecyclerView.LayoutParams(-1, -2));
            return new androidx.recyclerview.widget.RecyclerView.ViewHolder(box) {};
        }

        @Override
        public void onBindViewHolder(@NonNull androidx.recyclerview.widget.RecyclerView.ViewHolder holder,
                                     int position) {
            android.widget.LinearLayout box = (android.widget.LinearLayout) holder.itemView;
            box.removeAllViews();
            android.widget.TextView title = new android.widget.TextView(box.getContext());
            title.setText(getString(R.string.contributions_year,
                    calendar.get("totalContributions").getAsInt()));
            title.setPadding(0, 0, 0, box.getPaddingBottom() / 2);
            android.widget.HorizontalScrollView scroll =
                    new android.widget.HorizontalScrollView(box.getContext());
            scroll.setHorizontalScrollBarEnabled(false);
            com.maohub.ui.widget.ContributionsView graph = new com.maohub.ui.widget.ContributionsView(
                    box.getContext(), calendar.getAsJsonArray("weeks"));
            graph.setOnMonthClick(month -> mPresenter.loadMonth(month));
            scroll.addView(graph);
            box.addView(title);
            box.addView(scroll);
            scroll.post(() -> scroll.fullScroll(View.FOCUS_RIGHT));
        }
    }
}
