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
import com.maohub.util.PinnedRepos;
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
    private LinearLayout row1;
    private LinearLayout row2;
    private DaoSession daoSession;
    private View recentSection;
    private LinearLayout recentList;
    private View pinnedSection;
    private LinearLayout pinnedList;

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
        row1 = root.findViewById(R.id.home_row1);
        row2 = root.findViewById(R.id.home_row2);
        recentSection = root.findViewById(R.id.home_recent_section);
        recentList = root.findViewById(R.id.home_recent);
        pinnedSection = root.findViewById(R.id.home_pinned_section);
        pinnedList = root.findViewById(R.id.home_pinned);
        root.findViewById(R.id.home_pinned_edit).setOnClickListener(v -> editPinned());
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
        addTile(row2, R.drawable.ic_menu_trending, R.string.trending,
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
        loadPinned();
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
        if (recentList.getChildCount() > 0) {
            View last = recentList.getChildAt(recentList.getChildCount() - 1);
            ((LinearLayout.LayoutParams) last.getLayoutParams()).setMarginEnd(0);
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
    
    private void editPinned() {
        List<String> pins = PinnedRepos.getAll();
        RecyclerView list = new RecyclerView(getActivity());
        list.setLayoutManager(new LinearLayoutManager(getActivity()));

        ItemTouchHelper helper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
        	@Override
        	public boolean onMove(RecyclerView rv, RecyclerView.ViewHolder from,
                              	RecyclerView.ViewHolder to) {
            	int a = from.getBindingAdapterPosition();
            	int b = to.getBindingAdapterPosition();
            	Collections.swap(pins, a, b);
            	rv.getAdapter().notifyItemMoved(a, b);
            	return true;
        	}

        	@Override
        	public void onSwiped(RecyclerView.ViewHolder holder, int direction) {
        	}
    	});

    	list.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
       	 @Override
       	 public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
            	View row = getLayoutInflater().inflate(R.layout.item_pin_edit, parent, false);
            	RecyclerView.ViewHolder holder = new RecyclerView.ViewHolder(row) {};
            	row.findViewById(R.id.drag_handle).setOnTouchListener((v, e) -> {
                	if (e.getActionMasked() == MotionEvent.ACTION_DOWN) helper.startDrag(holder);
               	 return false;
            	});
           	 return holder;
       	 }

       	 @Override
        	public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
           	 ((TextView) holder.itemView.findViewById(R.id.repo_name)).setText(pins.get(position));
      	  }

        	@Override
        	public int getItemCount() {
            	return pins.size();
       	 }
   	 });
    	helper.attachToRecyclerView(list);

    	new AlertDialog.Builder(getActivity())
            	.setTitle(R.string.home_pinned)
            	.setView(list)
            	.setPositiveButton(R.string.save, (d, w) -> {
               	 PinnedRepos.setOrder(pins);
               	 loadPinned();
            	})
            	.setNegativeButton(R.string.cancel, null)
            	.show();
	}
}