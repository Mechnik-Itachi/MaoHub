package com.maohub.ui.activity;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.tabs.TabLayout;

import com.maohub.AppData;
import com.maohub.R;
import com.maohub.common.GlideApp;
import com.maohub.databinding.ActivityRepositoryBinding;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerActivityComponent;
import com.maohub.inject.module.ActivityModule;
import com.maohub.mvp.contract.IRepositoryContract;
import com.maohub.mvp.model.Branch;
import com.maohub.mvp.model.Repository;
import com.maohub.mvp.presenter.RepositoryPresenter;
import com.maohub.ui.activity.base.PagerActivity;
import com.maohub.ui.adapter.BranchesAdapter;
import com.maohub.ui.adapter.base.BaseViewHolder;
import com.maohub.ui.adapter.base.FragmentPagerModel;
import com.maohub.ui.fragment.ActionsFragment;
import com.maohub.ui.fragment.ActivityFragment;
import com.maohub.ui.fragment.CommitsFragment;
import com.maohub.ui.fragment.RepoFilesFragment;
import com.maohub.ui.fragment.RepoInfoFragment;
import com.maohub.util.AppOpener;
import com.maohub.util.AppUtils;
import com.maohub.util.BundleHelper;
import com.maohub.util.PinnedRepos;
import com.maohub.util.PrefUtils;
import com.maohub.util.StringUtils;
import com.maohub.util.ViewUtils;

import java.util.ArrayList;
import java.util.Locale;


/**
 * Created by ThirtyDegreesRay on 2017/8/9 21:39:20
 */
//FIXME fix fragment not showImage from background
public class RepositoryActivity extends PagerActivity<RepositoryPresenter>
        implements IRepositoryContract.View {

    public static void show(@NonNull Context activity, @NonNull String owner,
                            @NonNull String repoName) {
        Intent intent = createIntent(activity, owner, repoName);
        if (activity instanceof MainActivity) {
            ((MainActivity) activity).pushScreen(com.maohub.ui.fragment.RepositoryScreenFragment
                    .create(intent.getExtras()), "repository");
            return;
        }
        activity.startActivity(intent);
    }
    
    public static void show(@NonNull Context activity, @NonNull Repository repository) {
        Intent intent = new Intent(activity, RepositoryActivity.class);
        intent.putExtra("repository", repository);
        if (activity instanceof MainActivity) {
            ((MainActivity) activity).pushScreen(com.maohub.ui.fragment.RepositoryScreenFragment
                    .create(intent.getExtras()), "repository");
            return;
        }
        activity.startActivity(intent);
    }

    public static Intent createIntent(@NonNull Context activity, @NonNull String owner,
                            @NonNull String repoName) {
        return new Intent(activity, RepositoryActivity.class)
                .putExtras(BundleHelper.builder()
                        .put("owner", owner)
                        .put("repoName", repoName)
                        .build());
    }

    ImageView userImageViewBg;
    ProgressBar loader;
    TextView desc;
    TextView info;
    TextView toolbarTitle;
    TextView toolbarBranch;
	View toolbarTitleContainer;

    @Override
    protected void setupActivityComponent(AppComponent appComponent) {
        DaggerActivityComponent.builder()
                .appComponent(appComponent)
                .activityModule(new ActivityModule(getActivity()))
                .build()
                .inject(this);
    }

    @Nullable
    @Override
    protected int getContentView() {
        return R.layout.activity_repository;
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if(mPresenter.getRepository() != null){
            getMenuInflater().inflate(R.menu.menu_repository, menu);
            MenuItem starItem = menu.findItem(R.id.action_star);
            MenuItem bookmark = menu.findItem(R.id.action_bookmark);
            starItem.setTitle(mPresenter.isStarred() ? R.string.unstar : R.string.star);
            starItem.setIcon(mPresenter.isStarred() ?
                    R.drawable.ic_star_title : R.drawable.ic_un_star_title);
            menu.findItem(R.id.action_watch).setTitle(mPresenter.isWatched() ?
                    R.string.unwatch : R.string.watch);
            menu.findItem(R.id.action_fork).setTitle(mPresenter.isFork() ?
                    R.string.forked : R.string.fork);
            menu.findItem(R.id.action_fork).setVisible(mPresenter.isForkEnable());
            bookmark.setTitle(mPresenter.isBookmarked() ?
                    getString(R.string.remove_bookmark) : getString(R.string.bookmark));
            menu.findItem(R.id.action_wiki).setVisible(mPresenter.getRepository().isHasWiki());
                    menu.findItem(R.id.action_pin).setTitle(
                    PinnedRepos.isPinned(pinName()) ? R.string.unpin : R.string.pin);
        }
        return true;
    }

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        setTransparentStatusBar();
        toolbar.setTitleTextAppearance(getActivity(), R.style.Toolbar_TitleText);
        toolbar.setSubtitleTextAppearance(getActivity(), R.style.Toolbar_Subtitle);
        setToolbarBackEnable();
        getSupportActionBar().setDisplayShowTitleEnabled(false);
        toolbarTitle.setText(mPresenter.getRepoName());
        toolbarTitle.setSelected(true);
        toolbarTitleContainer.setOnClickListener(v -> {
            if (mPresenter.getRepository() != null) mPresenter.loadBranchesAndTags();
        });
        float blur = 12 * getResources().getDisplayMetrics().density;
        userImageViewBg.setRenderEffect(
                RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP));
        final float radius = 16 * getResources().getDisplayMetrics().density;
        View headerBg = findViewById(R.id.header_bg);
        headerBg.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, -(int) radius, view.getWidth(), view.getHeight(), radius);
            }
        });
        headerBg.setClipToOutline(true);
        TypedArray bg = obtainStyledAttributes(new int[]{android.R.attr.windowBackground});
        toolbarLayout.setBackground(bg.getDrawable(0));
        toolbarLayout.setContentScrim(bg.getDrawable(0));
        bg.recycle();
        com.google.android.material.appbar.AppBarLayout appBar = findViewById(R.id.app_bar);
        com.google.android.material.appbar.AppBarLayout.Behavior behavior =
                new com.google.android.material.appbar.AppBarLayout.Behavior() {
            @Override
            public boolean onStartNestedScroll(androidx.coordinatorlayout.widget.CoordinatorLayout parent,
                    com.google.android.material.appbar.AppBarLayout child, View directTargetChild,
                    View target, int axes, int type) {
                return viewPager.getCurrentItem() == 0 && super.onStartNestedScroll(
                        parent, child, directTargetChild, target, axes, type);
            }
        };
        behavior.setDragCallback(new com.google.android.material.appbar.AppBarLayout.Behavior.DragCallback() {
            @Override
            public boolean canDrag(@NonNull com.google.android.material.appbar.AppBarLayout layout) {
                return viewPager.getCurrentItem() == 0;
            }
        });
        ((androidx.coordinatorlayout.widget.CoordinatorLayout.LayoutParams) appBar.getLayoutParams())
                .setBehavior(behavior);
        appBar.addOnOffsetChangedListener((layout, offset) -> {
            int range = layout.getTotalScrollRange();
            float collapsed = range == 0 ? 0f : (float) -offset / range;
            toolbar.getBackground().mutate().setAlpha(140 + Math.round(115 * collapsed));
        });
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_star) {
            starRepo(!mPresenter.isStarred());
            return true;
        } else if (item.getItemId() == R.id.action_branch) {
            mPresenter.loadBranchesAndTags();
            return true;
        } else if (item.getItemId() == R.id.action_share) {
            AppOpener.shareText(getActivity(), mPresenter.getRepository().getHtmlUrl());
            return true;
        } else if (item.getItemId() == R.id.action_open_in_browser) {
            AppOpener.openInCustomTabsOrBrowser(getActivity(), mPresenter.getRepository().getHtmlUrl());
            return true;
        } else if (item.getItemId() == R.id.action_copy_url) {
            AppUtils.copyToClipboard(getActivity(), mPresenter.getRepository().getHtmlUrl());
            return true;
        } else if (item.getItemId() == R.id.action_copy_clone_url) {
            AppUtils.copyToClipboard(getActivity(), mPresenter.getRepository().getCloneUrl());
            return true;
        } else if (item.getItemId() == R.id.action_watch) {
            mPresenter.watchRepo(!mPresenter.isWatched());
            invalidateOptionsMenu();
            showSuccessToast(mPresenter.isWatched() ?
                    getString(R.string.watched) : getString(R.string.unwatched));
            return true;
        } else if (item.getItemId() == R.id.action_fork) {
            if(!mPresenter.getRepository().isFork()) forkRepo();
            return true;
        } else if (item.getItemId() == R.id.action_releases) {
            showReleases();
            return true;
        } else if (item.getItemId() == R.id.action_wiki) {
            WikiActivity.show(getActivity(), mPresenter.getRepository().getOwner().getLogin(),
                    mPresenter.getRepository().getName());
            return true;
        } else if (item.getItemId() == R.id.action_download_source_zip) {
            AppOpener.startDownload(getActivity(), mPresenter.getZipSourceUrl(),
                    mPresenter.getZipSourceName());
            return true;
        } else if (item.getItemId() == R.id.action_download_source_tar) {
            AppOpener.startDownload(getActivity(), mPresenter.getTarSourceUrl(),
                    mPresenter.getTarSourceName());
            return true;
        } else if (item.getItemId() == R.id.action_bookmark) {
            mPresenter.bookmark(!mPresenter.isBookmarked());
            invalidateOptionsMenu();
            showSuccessToast(mPresenter.isBookmarked() ?
                    getString(R.string.bookmark_saved) : getString(R.string.bookmark_removed));
            return true;
        } else if (item.getItemId() == R.id.action_pin) {
            boolean pinned = PinnedRepos.toggle(pinName());
            invalidateOptionsMenu();
            showSuccessToast(getString(pinned ? R.string.pinned : R.string.unpinned));
            return true;
        } else if (item.getItemId() == R.id.action_lists) {
            showInfoToast(getString(R.string.lists_soon));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void starRepo(boolean star){
        mPresenter.starRepo(star);
        invalidateOptionsMenu();
        showSuccessToast(mPresenter.isStarred() ?
                getString(R.string.starred) : getString(R.string.unstarred));
    }

    @Override
    public void showRepo(Repository repo) {
//        setToolbarTitle(repo.getFullName(), repo.getDefaultBranch());
        desc.setText(repo.getDescription());
        setBranchTitle(repo.getDefaultBranch());
        info.setVisibility(View.GONE);

        if (pagerAdapter.getCount() == 0) {
            pagerAdapter.setPagerList(FragmentPagerModel
                    .createRepoPagerList(getActivity(), repo, getFragments()));
            tabLayout.setVisibility(View.VISIBLE);
            tabLayout.setupWithViewPager(viewPager);
            viewPager.setAdapter(pagerAdapter);
            setupTabs();
            showFirstPager();

            GlideApp.with(getActivity())
                    .load(repo.getOwner().getAvatarUrl())
                    .onlyRetrieveFromCache(!PrefUtils.isLoadImageEnable())
                    .into(userImageViewBg);
        } else {
            noticeRepositoryUpdated(repo);
        }
        invalidateOptionsMenu();
    }

    @Override
    public void showBranchesAndTags(final ArrayList<Branch> list, Branch curBranch) {
        BranchesAdapter branchesAdapter = new BranchesAdapter(getActivity(), curBranch.getName());
        branchesAdapter.setData(list);

        final RecyclerView recyclerView = new RecyclerView(getActivity());
        recyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));
        recyclerView.setAdapter(branchesAdapter);

        final AlertDialog alertDialog = new AlertDialog.Builder(getActivity())
                .setCancelable(true)
                .setTitle(getString(R.string.select_branch))
                .setView(recyclerView)
                .setNegativeButton(getString(R.string.cancel), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.cancel();
                    }
                })
                .show();

        branchesAdapter.setOnItemClickListener(new BaseViewHolder.OnItemClickListener() {
            @Override
            public void onItemClick(int position, @NonNull View view) {
                Branch branch = list.get(position);
                mPresenter.getRepository().setDefaultBranch(branch.getName());
                mPresenter.setCurBranch(branch);
                noticeBranchChanged(branch);
//                showRepo(mPresenter.getRepository());
                setBranchTitle(branch.getName());
                alertDialog.dismiss();
            }
        });

    }

    private void forkRepo(){
        new AlertDialog.Builder(getActivity())
                .setCancelable(true)
                .setTitle(R.string.warning_dialog_tile)
                .setMessage(R.string.fork_warning_msg)
                .setNegativeButton(R.string.cancel, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.cancel();
                    }
                })
                .setPositiveButton(R.string.fork, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        mPresenter.createFork();
                    }
                }).show();
    }

    private void showReleases(){
        ReleasesActivity.show(getActivity(), mPresenter.getRepository().getOwner().getLogin(),
                mPresenter.getRepository().getName());
    }

    @Override
    public void showLoading() {
        super.showLoading();
        loader.setVisibility(View.VISIBLE);
    }

    @Override
    public void hideLoading() {
        super.hideLoading();
        loader.setVisibility(View.GONE);
    }

    private void noticeBranchChanged(Branch branch){
        for(FragmentPagerModel pagerModel : pagerAdapter.getPagerList()){
            if(pagerModel.getFragment() instanceof RepositoryListener){
                ((RepositoryListener)pagerModel.getFragment()).onBranchChanged(branch);
            }
        }
    }

    private void setBranchTitle(String name){
    	toolbarBranch.setText(name + " ▾");
	}

    private void noticeRepositoryUpdated(Repository repository){
        for(FragmentPagerModel pagerModel : pagerAdapter.getPagerList()){
            if(pagerModel.getFragment() instanceof RepositoryListener){
                ((RepositoryListener)pagerModel.getFragment()).onRepositoryInfoUpdated(repository);
            }
        }
    }

    private void setupTabs() {
        TabLayout tabs = findViewById(R.id.tab_layout);
        int[] icons = {R.drawable.ic_info_title, R.drawable.ic_folder, R.drawable.ic_commit,
                R.drawable.ic_activity, R.drawable.ic_run_play};
        TypedArray a = obtainStyledAttributes(new int[]{android.R.attr.textColorSecondary});
        int normal = a.getColor(0, 0);
        a.recycle();
        int selected = ViewUtils.getAccentColor(this);
    
        tabs.setTabTextColors(normal, selected);
        tabs.setTabIconTint(new ColorStateList(
                new int[][]{{android.R.attr.state_selected}, {}},
                new int[]{selected, normal}));
    
        int size = Math.round(16 * getResources().getDisplayMetrics().density);
        for (int i = 0; i < icons.length && i < tabs.getTabCount(); i++) {
            LayerDrawable icon = new LayerDrawable(new Drawable[]{getDrawable(icons[i]).mutate()});
            icon.setLayerSize(0, size, size);
            tabs.getTabAt(i).setIcon(icon);
        }
        for (int id : new int[]{R.id.stargazers_lay, R.id.froks_lay,
                R.id.watchers_lay, R.id.issues_lay}) {
            android.view.ViewGroup g = findViewById(id);
            ((android.widget.ImageView) g.getChildAt(0)).setColorFilter(normal);
            ((android.widget.TextView) g.getChildAt(1)).setTextColor(normal);
        }
        android.view.View counters = (android.view.View) findViewById(R.id.stargazers_lay).getParent();
        counters.getBackground().mutate().setAlpha(140);
        counters.setClipToOutline(true);
        tabs.setClipToOutline(true);
    }

    public interface RepositoryListener{
        void onRepositoryInfoUpdated(Repository repository);
        void onBranchChanged(Branch branch);
    }

    @Override
    public void onAttachFragment(Fragment fragment) {
        super.onAttachFragment(fragment);
    }

    @Override
    public int getPagerSize() {
        return 5;
    }

    @Override
    protected int getFragmentPosition(Fragment fragment) {
        if(fragment instanceof RepoInfoFragment){
            return 0;
        }else if(fragment instanceof RepoFilesFragment){
            return 1;
        }else if(fragment instanceof CommitsFragment){
            return 2;
        }else if(fragment instanceof ActivityFragment){
            return 3;
        }else if(fragment instanceof ActionsFragment){
            return 4;
        }else
            return -1;
    }

    @Override
    protected void onBindViews() {
        super.onBindViews();
        ActivityRepositoryBinding binding = ActivityRepositoryBinding.bind(((android.view.ViewGroup) findViewById(android.R.id.content)).getChildAt(0));
        userImageViewBg = binding.userAvatarBg;
        loader = binding.loader;
        desc = binding.desc;
        info = binding.info;
        toolbarTitle = binding.toolbarTitle;
        toolbarBranch = binding.toolbarBranch;
        toolbarTitleContainer = binding.toolbarTitleContainer;
    }
    
    private String pinName() {
        return mPresenter.getRepository().getOwner().getLogin()
                + "/" + mPresenter.getRepository().getName();
    }
    
    @Override
    protected boolean drawBehindStatusBar() {
        return true;
    }
    
    @Override
    protected void onStatusBarInset(int top) {
        setTopMargin(findViewById(R.id.toolbar), top);
        setTopMargin(findViewById(R.id.header_text),
                top + Math.round(86 * getResources().getDisplayMetrics().density));
    }
    
    private void setTopMargin(View view, int margin) {
        android.view.ViewGroup.MarginLayoutParams lp =
                (android.view.ViewGroup.MarginLayoutParams) view.getLayoutParams();
        lp.topMargin = margin;
        view.setLayoutParams(lp);
    }
    
    @Override
    public void onPageSelected(int position) {
        super.onPageSelected(position);
        ((com.google.android.material.appbar.AppBarLayout) findViewById(R.id.app_bar))
                .setExpanded(position == 0, true);
    }
}
