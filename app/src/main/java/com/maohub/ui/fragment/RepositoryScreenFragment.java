package com.maohub.ui.fragment;

import android.content.DialogInterface;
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
import com.maohub.mvp.contract.IRepositoryContract;
import com.maohub.mvp.model.Branch;
import com.maohub.mvp.model.Repository;
import com.maohub.mvp.presenter.RepositoryPresenter;
import com.maohub.ui.activity.RepositoryActivity.RepositoryListener;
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
import com.maohub.util.PinnedRepos;
import com.maohub.util.PrefUtils;
import com.maohub.util.StringUtils;
import com.maohub.util.ViewUtils;
import java.util.ArrayList;
import java.util.Locale;
import androidx.appcompat.widget.Toolbar;
import androidx.viewpager.widget.ViewPager;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.ui.activity.RepositoryActivity;
import com.maohub.ui.activity.ReleasesActivity;
import com.maohub.ui.activity.WikiActivity;
import com.maohub.ui.adapter.base.FragmentViewPagerAdapter;
import com.maohub.ui.fragment.base.BaseFragment;
import java.util.Arrays;
import java.util.List;
import android.view.LayoutInflater;

public class RepositoryScreenFragment extends BaseFragment<RepositoryPresenter>
        implements IRepositoryContract.View {

    public static RepositoryScreenFragment create(Bundle args) {
        RepositoryScreenFragment f = new RepositoryScreenFragment();
        f.setArguments(args);
        return f;
    }

    private View root;
    private Toolbar toolbar;
    private TabLayout tabLayout;
    private ViewPager viewPager;
    private com.google.android.material.appbar.CollapsingToolbarLayout toolbarLayout;
    private FragmentViewPagerAdapter pagerAdapter;
    private List<FragmentPagerModel> pages;

    ImageView userImageViewBg;
    ProgressBar loader;
    TextView desc;
    TextView info;
    TextView toolbarTitle;
    TextView toolbarBranch;
    View toolbarTitleContainer;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_repository;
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
    protected void onBindViews(View view) {
        super.onBindViews(view);
        root = view;
        toolbar = view.findViewById(R.id.toolbar);
        tabLayout = view.findViewById(R.id.tab_layout);
        viewPager = view.findViewById(R.id.view_pager);
        toolbarLayout = view.findViewById(R.id.toolbar_layout);
        ActivityRepositoryBinding binding = ActivityRepositoryBinding.bind(view);
        userImageViewBg = binding.userAvatarBg;
        loader = binding.loader;
        desc = binding.desc;
        info = binding.info;
        toolbarTitle = binding.toolbarTitle;
        toolbarBranch = binding.toolbarBranch;
        toolbarTitleContainer = binding.toolbarTitleContainer;
    }

    @Override
    protected void initFragment(Bundle savedInstanceState) {
        pages = null;
        pagerAdapter = new FragmentViewPagerAdapter(getChildFragmentManager());
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> getParentFragmentManager().popBackStack());
        toolbar.setOnMenuItemClickListener(this::onMenuClick);
        androidx.core.view.WindowInsetsCompat insets = androidx.core.view.ViewCompat
                .getRootWindowInsets(requireActivity().getWindow().getDecorView());
        if (insets != null) {
            int top = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.statusBars()).top;
            setTopMargin(toolbar, top);
            setTopMargin(root.findViewById(R.id.header_text),
                    top + Math.round(86 * getResources().getDisplayMetrics().density));
        }
        toolbarTitle.setText(mPresenter.getRepoName());
        toolbarTitle.setSelected(true);
        toolbarTitleContainer.setOnClickListener(v -> {
            if (mPresenter.getRepository() != null) mPresenter.loadBranchesAndTags();
        });
        float blur = 12 * getResources().getDisplayMetrics().density;
        userImageViewBg.setRenderEffect(
                RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP));
        final float radius = 16 * getResources().getDisplayMetrics().density;
        View headerBg = root.findViewById(R.id.header_bg);
        headerBg.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, -(int) radius, view.getWidth(), view.getHeight(), radius);
            }
        });
        headerBg.setClipToOutline(true);
        TypedArray bg = requireContext().obtainStyledAttributes(new int[]{android.R.attr.windowBackground});
        toolbarLayout.setBackground(bg.getDrawable(0));
        toolbarLayout.setContentScrim(bg.getDrawable(0));
        bg.recycle();
        com.google.android.material.appbar.AppBarLayout appBar = root.findViewById(R.id.app_bar);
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
    public void invalidateOptionsMenu() {
        if (toolbar == null) return;
        if(mPresenter.getRepository() != null){
            toolbar.getMenu().clear();
            toolbar.inflateMenu(R.menu.menu_repository);
            Menu menu = toolbar.getMenu();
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
    }

    private boolean onMenuClick(MenuItem item) {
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
        return false;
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

        if (pages == null) {
            ArrayList<Fragment> fragments = new ArrayList<>(Arrays.asList(null, null, null, null, null));
            for (Fragment f : getChildFragmentManager().getFragments()) {
                if (f instanceof RepoInfoFragment) fragments.set(0, f);
                if (f instanceof RepoFilesFragment) fragments.set(1, f);
                if (f instanceof CommitsFragment) fragments.set(2, f);
                if (f instanceof ActivityFragment) fragments.set(3, f);
                if (f instanceof ActionsFragment) fragments.set(4, f);
            }
            pages = FragmentPagerModel.createRepoPagerList(getActivity(), repo, fragments);
            pagerAdapter.setPagerList(pages);
            tabLayout.setVisibility(View.VISIBLE);
            tabLayout.setupWithViewPager(viewPager);
            viewPager.setAdapter(pagerAdapter);
            setupTabs();
            viewPager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
                @Override
                public void onPageSelected(int position) {
                    pages.get(position).getFragment().onFragmentShowed();
                    ((com.google.android.material.appbar.AppBarLayout) root.findViewById(R.id.app_bar))
                            .setExpanded(position == 0, true);
                }
            });
            viewPager.postDelayed(() -> pages.get(viewPager.getCurrentItem())
                    .getFragment().onFragmentShowed(), 100);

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
        TabLayout tabs = root.findViewById(R.id.tab_layout);
        int[] icons = {R.drawable.ic_info_title, R.drawable.ic_folder, R.drawable.ic_commit,
                R.drawable.ic_activity, R.drawable.ic_run_play};
        TypedArray a = requireContext().obtainStyledAttributes(new int[]{android.R.attr.textColorSecondary});
        int normal = a.getColor(0, 0);
        a.recycle();
        int selected = ViewUtils.getAccentColor(requireContext());
    
        tabs.setTabTextColors(normal, selected);
        tabs.setTabIconTint(new ColorStateList(
                new int[][]{{android.R.attr.state_selected}, {}},
                new int[]{selected, normal}));
    
        int size = Math.round(16 * getResources().getDisplayMetrics().density);
        for (int i = 0; i < icons.length && i < tabs.getTabCount(); i++) {
            LayerDrawable icon = new LayerDrawable(new Drawable[]{requireContext().getDrawable(icons[i]).mutate()});
            icon.setLayerSize(0, size, size);
            tabs.getTabAt(i).setIcon(icon);
        }
        for (int id : new int[]{R.id.stargazers_lay, R.id.froks_lay,
                R.id.watchers_lay, R.id.issues_lay}) {
            android.view.ViewGroup g = root.findViewById(id);
            ((android.widget.ImageView) g.getChildAt(0)).setColorFilter(normal);
            ((android.widget.TextView) g.getChildAt(1)).setTextColor(normal);
        }
        android.view.View counters = (android.view.View) root.findViewById(R.id.stargazers_lay).getParent();
        counters.getBackground().mutate().setAlpha(140);
        counters.setClipToOutline(true);
        tabs.setClipToOutline(true);
    }

    private String pinName() {
        return mPresenter.getRepository().getOwner().getLogin()
                + "/" + mPresenter.getRepository().getName();
    }
    
    private void setTopMargin(View view, int margin) {
        android.view.ViewGroup.MarginLayoutParams lp =
                (android.view.ViewGroup.MarginLayoutParams) view.getLayoutParams();
        lp.topMargin = margin;
        view.setLayoutParams(lp);
    }
    
    public boolean handleBack() {
        if (pages == null) return false;
        Fragment current = pages.get(viewPager.getCurrentItem()).getFragment();
        return current instanceof RepoFilesFragment && ((RepoFilesFragment) current).onKeyDown(
                android.view.KeyEvent.KEYCODE_BACK, new android.view.KeyEvent(
                        android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_BACK));
    }
}
