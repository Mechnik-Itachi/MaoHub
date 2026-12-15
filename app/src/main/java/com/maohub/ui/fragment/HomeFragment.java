package com.maohub.ui.fragment;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.maohub.AppData;
import com.maohub.R;
import com.maohub.common.GlideApp;
import com.maohub.dao.DaoSession;
import com.maohub.dao.LocalRepo;
import com.maohub.dao.Trace;
import com.maohub.dao.TraceDao;
import com.maohub.inject.component.AppComponent;
import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.mvp.model.Repository;
import com.maohub.mvp.model.User;
import com.maohub.ui.activity.BookmarksActivity;
import com.maohub.ui.activity.IssuesActivity;
import com.maohub.ui.activity.NotificationsActivity;
import com.maohub.ui.activity.RepositoryActivity;
import com.maohub.ui.activity.SearchActivity;
import com.maohub.ui.activity.TrendingActivity;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.util.PrefUtils;
import com.maohub.util.StringUtils;

import java.util.List;

public class HomeFragment extends BaseFragment<IBaseContract.Presenter> {

    public static HomeFragment create() {
        return new HomeFragment();
    }

    private ImageView avatar;
    private TextView name;
    private TextView search;
    private LinearLayout row1;
    private LinearLayout row2;
    private DaoSession daoSession;
    private View recentSection;
    private LinearLayout recentList;

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_home;
    }

    @Override
    protected void setupFragmentComponent(AppComponent appComponent) {
        daoSession = appComponent.getDaoSession();
    }}

    @Override
    protected void onBindViews(View root) {
        super.onBindViews(root);
        avatar = root.findViewById(R.id.home_avatar);
        name = root.findViewById(R.id.home_name);
        search = root.findViewById(R.id.home_search);
        row1 = root.findViewById(R.id.home_row1);
        row2 = root.findViewById(R.id.home_row2);
        recentSection = root.findViewById(R.id.home_recent_section);
        recentList = root.findViewById(R.id.home_recent);
    }

    @Override
    protected void initFragment(Bundle savedInstanceState) {
        User user = AppData.INSTANCE.getLoggedUser();
        GlideApp.with(this)
                .load(user.getAvatarUrl())
                .onlyRetrieveFromCache(!PrefUtils.isLoadImageEnable())
                .circleCrop()
                .into(avatar);
        name.setText(StringUtils.isBlank(user.getName()) ? user.getLogin() : user.getName());

        search.setOnClickListener(v -> SearchActivity.show(getActivity()));

        addTile(row1, R.drawable.ic_issues, R.string.issues,
                () -> IssuesActivity.showForUser(getActivity()));
        addTile(row1, R.drawable.ic_notifications_black_24dp, R.string.notifications,
                () -> NotificationsActivity.show(getActivity()));
        addTile(row2, R.drawable.ic_menu_trending, R.string.trending_repos,
                () -> TrendingActivity.show(getActivity()));
        addTile(row2, R.drawable.ic_bookmark, R.string.bookmarks,
                () -> BookmarksActivity.show(getActivity()));
    }

    private void addTile(LinearLayout row, int icon, int title, Runnable action) {
        View tile = getLayoutInflater().inflate(R.layout.item_home_tile, row, false);
        ((ImageView) tile.findViewById(R.id.tile_icon)).setImageResource(icon);
        ((TextView) tile.findViewById(R.id.tile_title)).setText(title);
        tile.setOnClickListener(v -> action.run());
        row.addView(tile);
    }
    
    @Override
    public void onResume() {
        super.onResume();
        loadRecent();
    }

    private void loadRecent() {
        recentList.removeAllViews();
        List<Trace> traces = daoSession.getTraceDao().queryBuilder()
                .orderDesc(TraceDao.Properties.LatestTime)
                .limit(20)
                .list();
        int count = 0;
        for (Trace trace : traces) {
            if ("user".equals(trace.getType())) continue;
            LocalRepo localRepo = daoSession.getLocalRepoDao().load(trace.getRepoId());
            if (localRepo == null) continue;
            addChip(Repository.generateFromLocalRepo(localRepo));
            if (++count == 8) break;
        }
        recentSection.setVisibility(count == 0 ? View.GONE : View.VISIBLE);
    }

    private void addChip(Repository repo) {
        TextView chip = (TextView) getLayoutInflater()
                .inflate(R.layout.item_home_chip, recentList, false);
        chip.setText(repo.getName());
        chip.setOnClickListener(v -> RepositoryActivity.show(getActivity(),
                repo.getOwner().getLogin(), repo.getName()));
        recentList.addView(chip);
    }
}