package com.maohub.ui.fragment;

import android.os.Bundle;
import android.view.MotionEvent;
import android.view.ViewGroup;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.maohub.AppData;
import com.maohub.R;
import com.maohub.common.GlideApp;
import com.maohub.dao.DaoSession;
import com.maohub.dao.LocalRepo;
import com.maohub.dao.LocalUser;
import com.maohub.dao.Trace;
import com.maohub.dao.TraceDao;
import com.maohub.inject.component.AppComponent;
import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.mvp.model.Repository;
import com.maohub.mvp.model.User;
import com.maohub.ui.activity.BookmarksActivity;
import com.maohub.ui.activity.IssuesActivity;
import com.maohub.ui.activity.NotificationsActivity;
import com.maohub.ui.activity.PinEditActivity;
import com.maohub.ui.activity.ProfileActivity;
import com.maohub.ui.activity.RepositoryActivity;
import com.maohub.ui.activity.SearchActivity;
import com.maohub.ui.activity.TraceActivity;
import com.maohub.ui.activity.TrendingActivity;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.util.HomeTiles;
import com.maohub.util.PinnedRepos;
import com.maohub.ui.activity.DraftsActivity;
import com.maohub.ui.activity.RepoListActivity;
import com.maohub.ui.activity.TileEditActivity;
import com.maohub.util.PrefUtils;
import com.maohub.util.StringUtils;

import java.util.Collections;
import java.util.List;

public class HomeFragment extends BaseFragment<IBaseContract.Presenter> {

    public static HomeFragment create() {
        return new HomeFragment();
    }

    private ImageView avatar;
    private TextView name;
    private TextView search;
    private LinearLayout tiles;
    private DaoSession daoSession;
    private View recentSection;
    private LinearLayout recentList;
    private View pinnedSection;
    private LinearLayout pinnedList;
    private View historyAll;
    private View historyEmpty;

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_home;
    }

    @Override
    protected void setupFragmentComponent(AppComponent appComponent) {
        daoSession = appComponent.getDaoSession();
    }

    @Override
    protected void onBindViews(View root) {
        super.onBindViews(root);
        avatar = root.findViewById(R.id.home_avatar);
        name = root.findViewById(R.id.home_name);
        search = root.findViewById(R.id.home_search);
        tiles = root.findViewById(R.id.home_tiles);
        recentList = root.findViewById(R.id.home_recent);
        pinnedSection = root.findViewById(R.id.home_pinned_section);
        pinnedList = root.findViewById(R.id.home_pinned);
        root.findViewById(R.id.home_pinned_edit)
            .setOnClickListener(v -> PinEditActivity.show(getActivity()));
        historyAll = root.findViewById(R.id.home_history_all);
        historyEmpty = root.findViewById(R.id.home_history_empty);
        historyAll.setOnClickListener(v -> TraceActivity.show(getActivity()));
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
    }

    private void loadTiles() {
        tiles.removeAllViews();
        boolean grid = HomeTiles.isGrid();
        LinearLayout row = null;
        for (String id : HomeTiles.getAll()) {
            if (row == null || !grid || row.getChildCount() == 2) {
                row = new LinearLayout(getActivity());
                tiles.addView(row);
            }
            addTile(row, id);
        }
        if (grid && row != null && row.getChildCount() == 1) {
            row.addView(new View(getActivity()), new LinearLayout.LayoutParams(0, 0, 1));
            // отступы пустой половины как у плитки
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) row.getChildAt(1).getLayoutParams();
            lp.setMargins(((LinearLayout.LayoutParams) row.getChildAt(0).getLayoutParams()).leftMargin, 0,
                    ((LinearLayout.LayoutParams) row.getChildAt(0).getLayoutParams()).rightMargin, 0);
        }
    }

    private void addTile(LinearLayout row, String id) {
        View tile = getLayoutInflater().inflate(R.layout.item_home_tile, row, false);
        ((ImageView) tile.findViewById(R.id.tile_icon)).setImageResource(HomeTiles.icon(id));
        ((TextView) tile.findViewById(R.id.tile_title)).setText(HomeTiles.title(id));
        tile.setOnClickListener(v -> openTile(id));
        tile.setOnLongClickListener(v -> {
            TileEditActivity.show(getActivity());
            return true;
        });
        row.addView(tile);
    }

    private void openTile(String id) {
        String login = AppData.INSTANCE.getLoggedUser().getLogin();
        switch (id) {
            case "issues": IssuesActivity.showForUser(getActivity()); break;
            case "notifications": NotificationsActivity.show(getActivity()); break;
            case "trending": TrendingActivity.show(getActivity()); break;
            case "bookmarks": BookmarksActivity.show(getActivity()); break;
            case "repos": RepoListActivity.show(getActivity(),
                    RepositoriesFragment.RepositoriesType.OWNED, login); break;
            case "starred": RepoListActivity.show(getActivity(),
                    RepositoriesFragment.RepositoriesType.STARRED, login); break;
            case "drafts": DraftsActivity.show(getActivity()); break;
            case "news": ((com.maohub.ui.activity.MainActivity) getActivity()).openTab("news"); break;
            case "search": com.maohub.ui.activity.SearchActivity.show(getActivity()); break;
        }
    }
    
    @Override
    public void onResume() {
        super.onResume();
        loadTiles();
        loadRecent();
        loadPinned();
    }

    private void loadRecent() {
        recentList.removeAllViews();
        List<Trace> traces = daoSession.getTraceDao().listByLatestTime(20, 0);
        for (Trace trace : traces) {
            if ("user".equals(trace.getType())) {
                LocalUser localUser = daoSession.getLocalUserDao().load(trace.getUserId());
                if (localUser == null) continue;
                String login = User.generateFromLocalUser(localUser).getLogin();
                addChip(R.drawable.ic_menu_person, login,
                        () -> ProfileActivity.show(getActivity(), login));
            } else {
                LocalRepo localRepo = daoSession.getLocalRepoDao().load(trace.getRepoId());
                if (localRepo == null) continue;
                Repository repo = Repository.generateFromLocalRepo(localRepo);
                addChip(R.drawable.ic_menu_repo, repo.getName(),
                        () -> RepositoryActivity.show(getActivity(),
                                repo.getOwner().getLogin(), repo.getName()));
            }
            if (recentList.getChildCount() == 8) break;
        }
        int count = recentList.getChildCount();
        if (count > 0) {
            View last = recentList.getChildAt(count - 1);
            ((LinearLayout.LayoutParams) last.getLayoutParams()).setMarginEnd(0);
        }
        historyAll.setVisibility(traces.isEmpty() ? View.GONE : View.VISIBLE);
        historyEmpty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
    }

    private void addChip(int icon, String title, Runnable action) {
        TextView chip = (TextView) getLayoutInflater()
                .inflate(R.layout.item_home_chip, recentList, false);
        chip.setText(title);
        chip.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0);
        chip.setOnClickListener(v -> action.run());
        recentList.addView(chip);
    }
    
    private void loadPinned() {
        pinnedList.removeAllViews();
        List<String> pins = PinnedRepos.getAll();
        for (String fullName : pins) {
            int slash = fullName.indexOf('/');
            if (slash <= 0) continue;
            String owner = fullName.substring(0, slash);
            String repo = fullName.substring(slash + 1);
            View row = getLayoutInflater().inflate(R.layout.item_home_repo, pinnedList, false);
            ((TextView) row.findViewById(R.id.repo_name)).setText(fullName);
            row.setOnClickListener(v -> RepositoryActivity.show(getActivity(), owner, repo));
            pinnedList.addView(row);
        }
        pinnedSection.setVisibility(pinnedList.getChildCount() == 0 ? View.GONE : View.VISIBLE);
    }
}